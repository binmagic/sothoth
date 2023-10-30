package sothoth.ocean.tablemodel;

import com.github.benmanes.caffeine.cache.stats.CacheStats;
import com.mongodb.client.model.Indexes;
import meta.common.util.concurrent.ConcurrentHashSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.ocean.base.DbState;
import sothoth.ocean.base.Utils;
import sothoth.ocean.db.OceanDb;
import sothoth.ocean.db.OceanDbEnum;
import sothoth.ocean.db.mongodb.MongodbOceanDb;
import sothoth.ocean.transaction.LockOrderException;
import sothoth.ocean.util.UnitaryCache;
import sothoth.ocean.util.UnitaryCacheBuilder;

import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public abstract class MongodbTable<K, V> extends FlushableTable<K, V>
{
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    private final UnitaryCache<K, Record<K, V>> cached;
    private final AtomicLong nextKey = new AtomicLong();

    private ConcurrentHashMap<K, Record<K, V>> changed = Utils.newConcurrentHashMap();
    private ConcurrentHashSet<K> removed = Utils.newConcurrentHashSet();
    private ConcurrentHashMap<K, Record<K, V>> flushingChanged = Utils.newConcurrentHashMap();
    private ConcurrentHashSet<K> flushingRemoved = Utils.newConcurrentHashSet();
    private long flushingNextKey;
    /**
     * 正在把表里被改变的数据转存到数据库层，但是不包括数据库落盘的过程
     */
    private volatile boolean isFlushing = false;
    protected final MongodbOceanDb oceanDb;

    private volatile ConcurrentHashSet<K> flushingKeys = Utils.newConcurrentHashSet();

    protected MongodbTable(int id, String name, String lockName)
    {
        this(id, name, lockName, 10000, 60);
    }

    protected MongodbTable(int id, String name, String lockName, int localCacheSize)
    {
        this(id, name, lockName, localCacheSize, 60);
    }

    /**
     * Mongodb表构建器
     *
     * @param id 表的编号
     * @param name 表名
     * @param lockName 表使用的锁名
     * @param localCacheSize 缓存最大数量
     * @param expireMinutes 缓存过期时间（分钟）
     */
    protected MongodbTable(int id, String name, String lockName, int localCacheSize, int expireMinutes)
    {
        super(id, name, lockName);
        oceanDb = (MongodbOceanDb)OceanDb.getIns(OceanDbEnum.MONGODB);
        UnitaryCacheBuilder<K, Record<K, V>> unitaryCacheBuilder = new UnitaryCacheBuilder<>();
        unitaryCacheBuilder.setMainCacheMaximumSize(localCacheSize).setMainCacheExpireAfterAccess(expireMinutes, TimeUnit.MINUTES)
                .setMainCacheRecordStats(oceanDb.getRecordStatus());
        unitaryCacheBuilder.setNullCacheMaximumSize(localCacheSize).setNullCacheExpireAfterAccess(expireMinutes, TimeUnit.MINUTES);
        cached = unitaryCacheBuilder.build();

        nextKey.set(oceanDb.getNextKey(name));
        flushingNextKey = nextKey.get();
    }

    public long getCacheSize()
    {
        return cached.estimatedSize();
    }

    @Override
    public Long nextKey()
    {
        long next = nextKey.getAndIncrement();
        return (next << 12) + this.tableManager.getDatabaseId();
    }

    @Override
    protected Record<K, V> findRecord(K key, boolean withLock, RecordDbState recordDbState)
    {
        if (cached.isCachedNull(key))
        {
            return null;
        }
        Record<K, V> record = cached.getIfPresent(key);
        if (record != null)
        {
            if (isFlushing && record == flushingChanged.get(key))
            {
                // flushingChanged里的记录随时准备落盘，如果把原始记录返还给上层应用，上层应用可能修改它使数据变脏，还可能在集合序列化的时候产生并发错误，所以要复制一份。
                record = record.duplicate();
                cached.put(key, record);
            }
            return record;
        }

        record = changed.get(key);
        if (record != null)
        {
            cached.put(key, record);
            return record;
        }
        if (isFlushing)
        {
            record = flushingChanged.get(key);
            if (record != null)
            {
                record = record.duplicate();
                cached.put(key, record);
                return record;
            }
        }
        if (removed.contains(key) || isFlushing && flushingRemoved.contains(key))
        {
            return null;
        }

        if (flushingKeys.contains(key))
        { //cache记录被逐出，脏数据还在内存未完全落盘，此时不能直接查库，因为可能查到旧值，暂且做redo逻辑
            throw new LockOrderException();
        }

        V value = oceanDb.find(name, getKeyName(), key, getValueClass());
        if (value == null)
        {
            cached.put(key, null);
            if (recordDbState != null)
            {
                recordDbState.setDbState(DbState.NOT_EXIST);
            }
            return null;
        }
        value = regulateValue(value);
        record = new Record<>(this, key, value, DbState.EXIST);
        cached.put(key, record);
        return record;
    }

    @Override
    protected Record<K, V> findRecordInCache(K key)
    {
        if (cached.isCachedNull(key))
        {
            // LOGGER.info("[快速失败生效][findRecordInCache]");
            return null;
        }
        // LOGGER.info("[快速失败没有生效][findRecordInCache]");
        Record<K, V> record = cached.getIfPresent(key);
        if (record != null)
        {
            if (isFlushing && record == flushingChanged.get(key))
            {
                record = record.duplicate();
                cached.put(key, record);
            }
            return record;
        }

        record = changed.get(key);
        if (record != null)
        {
            cached.put(key, record);
            return record;
        }
        if (isFlushing)
        {
            record = flushingChanged.get(key);
            if (record != null)
            {
                record = record.duplicate();
                cached.put(key, record);
                return record;
            }
        }

        return null;
    }

    @Override
    protected void removeRecord(K key)
    {
        // 把被删除的记录放入空记录缓存
        cached.put(key, null);
        // LOGGER.info("[把被删除的记录放入空记录缓存]");
        changed.remove(key);
        removed.add(key);
    }

    @Override
    protected void putRecord(Record<K, V> record)
    {
        K key = record.getKey();
        // LOGGER.info("[从空记录缓存里移除加入的记录]");
        cached.put(key, record);
        changed.put(key, record);
        removed.remove(key);
    }

    @Override
    public boolean snapshot()
    {
        if (changed.isEmpty() && removed.isEmpty() && flushingNextKey == nextKey.get())
        {
            return false;
        }
        flushingChanged = changed;
        changed = Utils.newConcurrentHashMap();
        flushingRemoved = removed;
        removed = Utils.newConcurrentHashSet();
        flushingNextKey = nextKey.get();
        isFlushing = true;

        return true;
    }

    @Override
    public void flush() throws Exception
    {
        if (flushingNextKey != oceanDb.getNextKey(name))
        {
            oceanDb.setNextKey(name, flushingNextKey);
        }
        final String keyName = getKeyName();
        flushingRemoved.forEach(key -> oceanDb.remove(name, keyName, key));
        flushingChanged.forEach((key, record) -> {
            oceanDb.put(name, keyName, key, record.getValue(), record.getDbState(), record.getChangedFields(), record.getLastUptime());
            record.resetChangedFields();
            record.setDbState(DbState.EXIST);
        });

        if (oceanDb.getRecordStatus())
        {
            try
            {
                CacheStats stats = cached.stats();
                LOGGER.info("[Cache],table={},size={},total={},hit={},hitRate={},miss={},missRate={},loadAvg={},eviction={}", this.name, cached.estimatedSize(),
                        stats.requestCount(), stats.hitCount(), stats.hitRate(), stats.missCount(), stats.missRate(), stats.averageLoadPenalty(),
                        stats.evictionCount());
            }
            catch (Exception e)
            {
                LOGGER.error("log cache stats failed, table name " + name);
                e.printStackTrace();
            }
        }
    }

    @Override
    public void clearFlush()
    {
        flushingKeys.addAll(flushingChanged.keySet());
        flushingKeys.addAll(flushingRemoved);
        flushingChanged.clear();
        flushingRemoved.clear();
        isFlushing = false;
    }

    @Override
    public void reset()
    {
        flushingKeys = Utils.newConcurrentHashSet();
    }

    protected String getKeyName()
    {
        return "_id";
    }

    protected abstract Class<V> getValueClass();

    /**
     * 从缓存里清除记录
     *
     * @param key 指定要清除的key
     */
    @Override
    public void invalidateCache(K key)
    {
        super.invalidateCache(key);
        cached.invalidate(key);
    }

    /**
     * 这是专门提供给子类继承用的，对value的值进行某种调整
     */
    protected V regulateValue(V value)
    {
        return value;
    }

    @Override
    public void flushHotKeys()
    {
        oceanDb.flushHotKeysV2(name, getKey2changeTime(), this.getClass());
    }

    public void flushHotKeysV1()
    {
        ArrayList<Object> hotKeys = new ArrayList<>(cached.asMap().keySet());
        if (!hotKeys.isEmpty())
        {
            oceanDb.flushHotKeysV1(name, hotKeys);
            LOGGER.debug("table {} flush {} hot keys:{}...", name, hotKeys.size(), hotKeys.subList(0, Math.min(hotKeys.size(), 10)));
        }
    }

    @Override
    public void loadHotKeys()
    {
        if (!hotspotManger.needCacheChangedKey(name))
        {
            return;
        }
        @SuppressWarnings("unchecked") Set<Object> hotKeys = (Set<Object>)oceanDb.loadHotKeysV2(name, this.getClass());

        String tableGroup = hotspotManger.getTableGroup(name);

        hotspotManger.collectGroupHotKeys(tableGroup, hotKeys);

        //        if (!hotKeys.isEmpty())
        //        {
        //            hotKeys.parallelStream().forEach(this::getNoLock);
        //            LOGGER.debug("table {} load {} hot keys", name, hotKeys.size());
        //        }
    }

    void createIndex(String indexFieldName)
    {
        oceanDb.getDatabase().getCollection(name).createIndex(Indexes.ascending(indexFieldName));
    }
}
