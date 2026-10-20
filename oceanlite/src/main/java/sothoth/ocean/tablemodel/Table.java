package sothoth.ocean.tablemodel;

import meta.common.util.TimeUtils;
import sothoth.ocean.base.Change;
import sothoth.ocean.base.DbState;
import sothoth.ocean.base.Utils;
import sothoth.ocean.transaction.ITable;
import sothoth.ocean.transaction.LockOrderChecker;
import sothoth.ocean.transaction.RecordKey;
import sothoth.ocean.transaction.Transaction;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * [INPUT]: 依赖 Transaction 的当前事务与日志、RecordKey/RecordLocks 的记录锁、LockOrderChecker 的锁序、ListenerMap 的字段级监听、TableManager 的表注册表
 * [OUTPUT]: 对外提供 get/set/put/add/replace/remove/del/insert 数据操作族、getNoLock 的无锁读、commit/rollback/notifyListeners 表级收尾；
 *           暴露 findRecord/findRecordInCache/putRecord/removeRecord 四个抽象钩子给存储实现
 * [POS]: 表模型抽象基类，把"数据操作"统一成"写线程本地 TableLocalCache + 记 Log 供回滚"。存储差异全部下沉到子类
 *        （MemoryTable 直接继承本类，FileTable/MongodbTable 经 FlushableTable 继承），本类不含任何存储细节
 * [PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */
public abstract class Table<K, V> implements ITable, Storage<K, V>
{
    protected final int id;
    protected final String name;
    protected final String lockName;
    /**
     * 该表使用哪个锁。只要lockName不一样，lockOrder一定不一样，它就是lockName的另一种表达。
     * <br>
     * 此外，lockOrder会变成RecordKey的id。这样，RecordKey实际表达的是lockName+表记录的主键
     * FIXME 试想，如果把RecordKey里的id换成lockName，那么这个lockOrder是不是不需要了？
     */
    protected int lockOrder;
    Map<String, Change> initialChanges = null;
    final ListenerMap<K, V> listeners = new ListenerMap<>();
    final ThreadLocal<Boolean> haveListener = new ThreadLocal<>();

    public ConcurrentHashMap<K, Long> getKey2changeTime()
    {
        return key2changeTime;
    }

    final ConcurrentHashMap<K, Long> key2changeTime = new ConcurrentHashMap<>();
    final boolean needCacheChangedKey;
    /**
     * 仅仅为了事务处理而存在的线程级缓存
     */
    final ThreadLocal<TableLocalCache<K, V>> localCache = ThreadLocal.withInitial(TableLocalCache::new);
    protected final TableManager tableManager;
    protected final LockOrderChecker lockOrderChecker;
    protected final HotspotManger hotspotManger;

    protected Table(int id, String name, String lockName)
    {
        this.id = id;
        this.name = name;
        this.lockName = lockName.toLowerCase();
        //        lockOrder = Ocean.INSTANCE.getLockOrder(this.lockName);
        this.tableManager = TableManager.getInstance();
        this.tableManager.addTable(this);
        this.lockOrderChecker = LockOrderChecker.INSTANCE;
        this.lockOrderChecker.addLockNameAndTableId(lockName, id);
        this.hotspotManger = HotspotManger.getInstance();
        needCacheChangedKey = this.hotspotManger.needCacheChangedKey(name);
    }

    public final void setLockOrder(final int lockOrder)
    {
        this.lockOrder = lockOrder;
    }

    public final int getId()
    {
        return id;
    }

    public final String getName()
    {
        return name;
    }

    public final String getLockName()
    {
        return lockName;
    }

    public final int getLockOrder()
    {
        return lockOrder;
    }

    public final void addListener(String fieldName, Listener<K, V> listener)
    {
        listeners.addListener(fieldName, listener);
    }

    public final void removeListener(String fieldName, Listener<K, V> listener)
    {
        listeners.removeListener(fieldName, listener);
    }

    public final boolean haveListener(String fieldName)
    {
        return listeners.haveListener(fieldName);
    }

    final boolean haveListener()
    {
        if (haveListener.get() == null)
        {
            haveListener.set(!listeners.isEmpty());
        }
        return haveListener.get();
    }

    public final V get(K key)
    {
        if (key == null)
        {
            throw new NullPointerException();
        }

        TableLocalCache<K, V> cache = localCache.get();

        Record<K, V> record = cache.get(key);
        if (record != null)
        {
            return record.getValue();
        }

        record = lockAndFind(key, null);
        if (record == null)
        {
            return null;
        }

        Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);

        cache.put(record, false);
        return record.getValue();
    }

    /**
     * set接近于replace，是强制replace，不会失败。如果不存在就等同于add，如果刚刚删除了，会重新加回来。
     */
    public final void set(K key, V value)
    {
        if (key == null || value == null)
        {
            throw new NullPointerException();
        }

        TableLocalCache<K, V> cache = localCache.get();

        Record<K, V> record = cache.get(key);
        if (record != null)
        {
            switch (record.getState())
            {
                case NO_CHANGE:
                    cache.addOld(key, record.removeValue());
                    record.setValue(value);
                    record.setState(Record.State.REPLACE);
                    break;

                case ADD:
                case REPLACE:
                    record.removeValue();
                    record.setValue(value);
                    break;

                case REMOVE:
                    record.setValue(value);
                    record.setState(Record.State.REPLACE);
                    break;

                case CHANGE:
                    record.removeValue();
                    record.setValue(value);
                    record.setState(Record.State.REPLACE);
                    break;

                default:
            }
            return;
        }

        RecordDbState recordDbState = new RecordDbState();
        record = lockAndFind(key, recordDbState);
        if (record == null)
        {
            // 如果数据库里不存在的话，set就转化为add
            cache.put(new Record<>(this, key, value, recordDbState.getDbState(), Record.State.ADD), true);
        }
        else
        {
            Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);

            cache.addOld(key, record.removeValue());
            record.setValue(value);
            record.setState(Record.State.REPLACE);
            cache.put(record, false);
        }
    }

    /**
     * put接近于add，是强制add，无论什么情况都不会失败，比如前面删除了，调用put可以重新加回来 另一方面，它只查询缓存，不查询数据库，它不管数据库里是否已经有相同key的记录。这就给后续存入数据库时使用插入还是更新带来了问题。
     */
    public final void put(K key, V value)
    {
        if (key == null || value == null)
        {
            throw new NullPointerException();
        }

        TableLocalCache<K, V> cache = localCache.get();

        Record<K, V> record = cache.get(key);
        if (record != null)
        {
            switch (record.getState())
            {
                case NO_CHANGE:
                    cache.addOld(key, record.removeValue());
                    record.setValue(value);
                    record.setState(Record.State.ADD);
                    break;

                case ADD:
                    record.removeValue();
                    record.setValue(value);
                    break;

                case REMOVE:
                    record.setValue(value);
                    record.setState(Record.State.ADD);
                    break;

                case REPLACE:
                case CHANGE:
                    record.removeValue();
                    record.setValue(value);
                    record.setState(Record.State.ADD);
                    break;

                default:
            }
            return;
        }

        record = lockAndFindInCache(key);
        if (record == null)
        {
            cache.put(new Record<>(this, key, value, DbState.UNKNOWN, Record.State.ADD), true);
        }
        else
        {
            Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);

            cache.addOld(key, record.removeValue());
            record.setValue(value);
            record.setState(Record.State.ADD);
            cache.put(record, false);
        }
    }

    /**
     * <p>向数据库里插入内容。插入时推荐使用这个方法</p>
     * <p>线程级缓存里可以有，但是数据库里不能有，否则添加失败</p>
     * <p>如果线程级缓存里有的话，状态不能是删除，刚刚删除的记录不能重新添加</p>
     * <p>如果线程级缓存里有，而且状态不是删除，那么添加被视为更新</p>
     * <p>add有可能失败，它有一个不会失败的版本：put</p>
     */
    public final boolean add(K key, V value)
    {
        if (key == null || value == null)
        {
            throw new NullPointerException();
        }

        TableLocalCache<K, V> cache = localCache.get();

        Record<K, V> record = cache.get(key);
        if (record != null)
        {
            if (record.getState() != Record.State.REMOVE)
            {
                return false;
            }
            // 线程缓存里已经有了，添加就转变为更新
            record.setValue(value);
            record.setState(Record.State.REPLACE);
            return true;
        }

        RecordDbState recordDbState = new RecordDbState();
        record = lockAndFind(key, recordDbState);
        boolean isNotExists = record == null;
        if (isNotExists)
        {
            // 线程缓存和数据库里都没有，是最理想的状态，添加成功(缓存没有不代表数据库没有， record可能经历了get->removed,remove还没flush)
            cache.put(new Record<>(this, key, value, recordDbState.getDbState(), Record.State.ADD), true);
        }
        else
        {
            Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);
            cache.put(record, false);
        }
        return isNotExists;
    }

    /**
     * <p>更新数据库里的记录。更新时推荐使用这个方法</p>
     * <p>这里的更新会失败，不存在的记录和刚刚删除了的记录都会更新失败</p>
     * <p>replace有一个不会失败的版本：set</p>
     */
    public final boolean replace(K key, V value)
    {
        if (key == null || value == null)
        {
            throw new NullPointerException();
        }

        TableLocalCache<K, V> cache = localCache.get();

        Record<K, V> record = cache.get(key);
        if (record != null)
        {
            if (record.getState() == Record.State.REMOVE)
            {
                return false;
            }

            switch (record.getState())
            {
                case NO_CHANGE:
                    cache.addOld(key, record.removeValue());
                    record.setValue(value);
                    record.setState(Record.State.REPLACE);
                    break;

                case ADD:
                case REPLACE:
                    record.removeValue();
                    record.setValue(value);
                    break;

                case CHANGE:
                    record.removeValue();
                    record.setValue(value);
                    record.setState(Record.State.REPLACE);
                    break;
                default:
                    break;
            }
            return true;
        }

        record = lockAndFind(key, null);
        if (record == null)
        {
            return false;
        }

        Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);

        cache.addOld(key, record.removeValue());
        record.setValue(value);
        record.setState(Record.State.REPLACE);
        cache.put(record, false);
        return true;
    }

    public final K insert(V value)
    {
        if (value == null)
        {
            throw new NullPointerException();
        }

        Transaction transaction = Transaction.current();
        transaction.visitTable(this);

        K key = (K)nextKey();
        transaction.addLock(new RecordKey(lockOrder, key));
        TableLocalCache<K, V> cache = localCache.get();
        cache.put(new Record<>(this, key, value, DbState.NOT_EXIST, Record.State.ADD), true);
        return key;
    }

    /**
     * <p>remove和del都是删除记录，remove会去查询数据库，看看有没有要删除的记录，如果没有就什么都不做。</p>
     * <p>remove的性能比del差，因为它真的去查库了，好处是可以在flush的时候避免删除本不存在的记录.</p>
     * <p>不推荐使用此方法删除记录</p>
     */
    public final void remove(K key)
    {
        if (key == null)
        {
            throw new NullPointerException();
        }

        TableLocalCache<K, V> cache = localCache.get();
        Record<K, V> record = cache.get(key);
        if (record != null)
        {
            switch (record.getState())
            {
                case NO_CHANGE:
                case CHANGE:
                case REPLACE:
                    cache.addOld(key, record.removeValue());
                    record.setState(Record.State.REMOVE);
                    break;

                case ADD:
                    record.setValue(null);
                    cache.remove(key);
                    break;
                default:
                    break;
            }
            return;
        }

        record = lockAndFind(key, null);
        if (record == null)
        {
            return;
        }

        Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);

        record.setValue(null);
        record.setState(Record.State.REMOVE);
        cache.put(record, false);
    }

    /**
     * <p>del和remove都是删除记录，del不会查询数据库，它只查询Ocean缓存，如果不存在就生成一条记录，标记为Record.State.REMOVE</p>
     * <p>del的性能比remove好，推荐使用此方法删除记录</p>
     * <p>del可能的缺点是，在flush阶段，它会造成数据库尝试删除不存在的记录</p>
     */
    public final void del(K key)
    {
        if (key == null)
        {
            throw new NullPointerException();
        }

        TableLocalCache<K, V> cache = localCache.get();
        Record<K, V> record = cache.get(key);
        if (record != null)
        {
            switch (record.getState())
            {
                case NO_CHANGE:
                case CHANGE:
                case REPLACE:
                    cache.addOld(key, record.removeValue());
                    record.setState(Record.State.REMOVE);
                    break;

                case ADD:
                    record.setValue(null);
                    cache.remove(key);
                    break;
                default:
                    break;
            }
            return;
        }

        record = lockAndFindInCache(key);
        if (record == null)
        {
            record = new Record<>(this, key, null, DbState.UNKNOWN);
        }

        Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);

        record.setValue(null);
        record.setState(Record.State.REMOVE);
        cache.put(record, false);
    }

    /**
     * 查询一个Bean数据，比如ocean.bean.AccountData。
     * <br>
     * 先从事务的线程级缓存里查找，如果没有再从数据库里找，如果有还要看是不是删除状态
     */
    public final V getNoLock(K key)
    {
        if (key == null)
        {
            throw new NullPointerException();
        }

        TableLocalCache<K, V> cache = localCache.get();

        Record<K, V> record = cache.get(key);
        if (record != null)
        {
            if (record.getState() == Record.State.REMOVE)
            {
                return null;
            }

            return record.getValue();
        }

        record = findRecord(key, false, null);
        return record == null ? null : record.getValue();
    }

    public final void lock(Collection<K> keys)
    {
        Transaction transaction = Transaction.current();
        transaction.visitTable(this);
        keys.stream().map(k -> new RecordKey(lockOrder, k)).sorted().forEach(transaction::addLock);
    }

    @Override
    public final int hashCode()
    {
        return this.id;
    }

    @SuppressWarnings("unchecked")
    @Override
    public boolean equals(Object obj)
    {
        if (getClass() == obj.getClass())
        {
            return ((Table<K, V>)obj).id == id;
        }

        return false;
    }

    public abstract Long nextKey();

    protected abstract Record<K, V> findRecord(K key, boolean withLock, RecordDbState recordDbState);

    protected abstract Record<K, V> findRecordInCache(K key);

    protected abstract void putRecord(Record<K, V> record);

    protected abstract void removeRecord(K key);

    @Override
    public void commit() throws Exception
    {
        TableLocalCache<K, V> cache = localCache.get();
        // 事务提交时，线程级缓存就清除了。
        localCache.remove();
        haveListener.remove();

        for (Record<K, V> record : cache.getAllRecords())
        {
            Record.State state = record.getState();
            if (state == Record.State.ADD || state == Record.State.REPLACE || state == Record.State.CHANGE)
            {
                putRecord(record);
                if (needCacheChangedKey)
                {
                    key2changeTime.put(record.key, TimeUtils.timeMills());
                }
                record.setStateNoLog(Record.State.NO_CHANGE);
            }
            else if (state == Record.State.REMOVE)
            {
                removeRecord(record.getKey());
            }
        }
    }

    @Override
    public void rollback()
    {
        localCache.remove();
        haveListener.remove();
    }

    @Override
    public final void notifyListeners()
    {
        if (!haveListener())
        {
            return;
        }

        List<Record<K, V>> records = new ArrayList<>(localCache.get().getAllRecords());
        for (Record<K, V> record : records)
        {
            try
            {
                record.notifyListeners();
            }
            catch (Throwable e)
            {
                e.printStackTrace();
            }
        }
    }

    private Record<K, V> lockAndFind(K key, RecordDbState recordDbState)
    {
        Transaction transaction = Transaction.current();
        transaction.visitTable(this);
        transaction.addLock(new RecordKey(lockOrder, key));
        return findRecord(key, true, recordDbState);
    }

    private Record<K, V> lockAndFindInCache(K key)
    {
        Transaction transaction = Transaction.current();
        transaction.visitTable(this);
        transaction.addLock(new RecordKey(lockOrder, key));
        return findRecordInCache(key);
    }

    public void invalidateCache(K key)
    {
        TableLocalCache<K, V> cache = localCache.get();
        cache.remove(key);
    }
}
