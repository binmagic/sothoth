package sothoth.ocean.tablemodel;

import sothoth.common.Octets;
import sothoth.ocean.Ocean;
import sothoth.ocean.base.Utils;
import sothoth.ocean.base.Change;
import sothoth.ocean.transaction.ITable;
import sothoth.ocean.transaction.RecordKey;
import sothoth.ocean.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public abstract class Table<K, V> implements ITable
{
    protected final int id;
    protected final String name;
    protected final String lockName;
    protected final int lockOrder;
    Map<String, Change> initialChanges = null;
    final ListenerMap<K, V> listeners = new ListenerMap<>();
    final ThreadLocal<Boolean> haveListener = new ThreadLocal<>();
    /**
     * 仅仅为了事务处理而存在的线程级缓存
     */
    final ThreadLocal<TableLocalCache<K, V>> localCache = ThreadLocal.withInitial(TableLocalCache::new);

    protected Table(int id, String name, String lockName)
    {
        this.id = id;
        this.name = name;
        this.lockName = lockName.toLowerCase();
        Integer order = Ocean.INSTANCE.getLockOrder(this.lockName);
        if (order == null)
        {
            throw new RuntimeException("table " + name + " not assign lock order");
        }
        lockOrder = order;
        TableManager.getInstance().addTable(this);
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

        record = lockAndFind(key);
        if (record == null)
        {
            return null;
        }

        Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);

        cache.put(record, false);
        return record.getValue();
    }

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

        record = lockAndFind(key);
        if (record == null)
        {
            cache.put(new Record<K, V>(this, key, value, Record.State.ADD), true);
            return;
        }

        Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);

        cache.addOld(key, record.removeValue());
        record.setValue(value);
        record.setState(Record.State.REPLACE);
        cache.put(record, false);
    }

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
            cache.put(new Record<K, V>(this, key, value, Record.State.ADD), true);
            return;
        }

        Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);

        cache.addOld(key, record.removeValue());
        record.setValue(value);
        record.setState(Record.State.ADD);
        cache.put(record, false);
    }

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

            record.setValue(value);
            record.setState(Record.State.REPLACE);
            return true;
        }

        record = lockAndFind(key);
        if (record != null)
        {
            Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);

            cache.put(record, false);
            return false;
        }

        cache.put(new Record<>(this, key, value, Record.State.ADD), true);
        return true;
    }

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

        record = lockAndFind(key);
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

        K key = nextKey();

        RecordKey lock = new RecordKey(lockOrder, key);
        transaction.addLock(lock);
        TableLocalCache<K, V> cache = localCache.get();
        cache.put(new Record<K, V>(this, key, value, Record.State.ADD), true);
        return key;
    }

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
                    cache.addOld(key, record.removeValue());
                    record.setState(Record.State.REMOVE);
                    break;

                case ADD:
                    record.setValue(null);
                    cache.remove(key);
                    break;

                case CHANGE:
                case REPLACE:
                    cache.addOld(key, record.removeValue());
                    record.setState(Record.State.REMOVE);
                    break;
                default:
                    break;
            }
            return;
        }

        record = lockAndFind(key);
        if (record == null)
        {
            return;
        }

        Utils.assertTrue(record.getState() == Record.State.NO_CHANGE);

        record.setValue(null);
        record.setState(Record.State.REMOVE);
        cache.put(record, false);
    }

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
                    cache.addOld(key, record.removeValue());
                    record.setState(Record.State.REMOVE);
                    break;

                case ADD:
                    record.setValue(null);
                    cache.remove(key);
                    break;

                case CHANGE:
                case REPLACE:
                    cache.addOld(key, record.removeValue());
                    record.setState(Record.State.REMOVE);
                    break;
                default:
                    break;
            }
            return;
        }

        record = lockAndFindInCache(key);
        if (record == null)
        {
            record = new Record<K, V>(this, key, null);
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

        record = findRecord(key, false);
        return record == null ? null : record.getValue();
    }

    public final void lock(java.util.Collection<K> keys)
    {
        Transaction transaction = Transaction.current();
        transaction.visitTable(this);

        for (K key : keys)
        {
            transaction.addLock(new RecordKey(lockOrder, key));
        }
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

    public abstract K nextKey();

    protected abstract Record<K, V> findRecord(K key, boolean withLock);

    protected abstract Record<K, V> findRecordInCache(K key);

    protected abstract void putRecord(Record<K, V> record);

    protected abstract void removeRecord(K key);

    protected abstract Octets marshalKey(K key);

    protected abstract Octets marshalValue(V value);

    protected abstract K unmarshalKey(Octets oc);

    protected abstract V unmarshalValue(Octets oc);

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
                record.setStateNoLog(Record.State.NO_CHANGE);
            }
            else if (state == Record.State.REMOVE)
            {
                removeRecord(record.getKey());
            }
        }
    }

    public void rollback()
    {
        localCache.remove();
        haveListener.remove();
    }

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

    private Record<K, V> lockAndFind(K key)
    {
        Transaction transaction = Transaction.current();
        transaction.visitTable(this);
        Record<K, V> record = null;
        RecordKey lock = new RecordKey(lockOrder, key);
        transaction.addLock(lock);
        record = findRecord(key, true);

        return record;
    }

    private Record<K, V> lockAndFindInCache(K key)
    {
        Transaction transaction = Transaction.current();
        transaction.visitTable(this);
        Record<K, V> record = null;
        RecordKey lock = new RecordKey(lockOrder, key);
        transaction.addLock(lock);
        record = findRecordInCache(key);

        return record;
    }
}
