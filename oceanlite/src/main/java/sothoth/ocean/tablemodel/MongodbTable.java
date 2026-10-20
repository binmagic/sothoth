package sothoth.ocean.tablemodel;

import com.github.benmanes.caffeine.cache.stats.CacheStats;
import com.mongodb.client.model.Indexes;
import meta.common.util.concurrent.ConcurrentHashSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.ocean.Ocean;
import sothoth.ocean.base.DbState;
import sothoth.ocean.base.Utils;
import sothoth.ocean.db.Mongodb;
import sothoth.ocean.metrics.OceanMeterManger;
import sothoth.ocean.util.UnitaryCache;
import sothoth.ocean.util.UnitaryCacheBuilder;

import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * [INPUT]: 依赖 db.Mongodb 的批量读写、OceanMeterManger 的缓存指标、util.UnitaryCache(Caffeine) 的主缓存+负缓存、FlushableTable 的落盘骨架
 * [OUTPUT]: 实现 Table 的四个存储钩子；对外提供 snapshot/flush 的落盘两段式、invalidateCache、热数据 flushHotKeys/loadHotKeys、缓存容量与过期调节
 * [POS]: Table 的 MongoDB 实现，也是三级缓存里第二级（共享 Caffeine 主缓存 + 独立负缓存）的所在地。
 *        putRecord() 是唯一清负缓存的地方，因此它同时也是事务对其它线程可见的时刻；findRecord() 首行的 isCachedNull 短路
 *        则是"读不到刚写入的数据"这类问题的表现入口
 * [PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */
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
    protected final Mongodb mongodb;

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
        mongodb = (Mongodb)Ocean.getInstance().getOceanDb();
        final boolean recordStatus = mongodb.getRecordStatus();
        final int initialCapacity = Math.min(256, localCacheSize / 16);

        UnitaryCacheBuilder<K, Record<K, V>> cacheBuilder = new UnitaryCacheBuilder<>();
        cacheBuilder.setEvictionListener((key, value, cause) -> LOGGER.info(
                "[Cache Eviction][table={}][key={}][cause={}]", name, key, cause));
        cacheBuilder.setMainCacheMaximumSize(localCacheSize).setMainInitialCapacity(initialCapacity)
                .setMainCacheExpireAfterAccess(expireMinutes, TimeUnit.MINUTES).setMainCacheRecordStats(recordStatus);
        cacheBuilder.setNullCacheMaximumSize(localCacheSize).setNullInitialCapacity(initialCapacity)
                .setNullCacheExpireAfterAccess(expireMinutes, TimeUnit.MINUTES).setNullCacheRecordStats(recordStatus);
        cached = cacheBuilder.build();

        nextKey.set(mongodb.getNextKey(name));
        flushingNextKey = nextKey.get();
        // 把这个表注册到指标采集系统
        if (recordStatus)
        {
            OceanMeterManger.registerTableCache(name, cached);
        }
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

        V value = mongodb.find(name, getKeyName(), key, getValueClass());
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
    public int flush() throws Exception
    {
        if (flushingNextKey != mongodb.getNextKey(name))
        {
            mongodb.setNextKey(name, flushingNextKey);
        }
        final String keyName = getKeyName();
        flushingRemoved.forEach(key -> mongodb.remove(name, keyName, key));
        flushingChanged.forEach((key, record) -> {
            mongodb.put(name, keyName, key, record.getValue(), record.getDbState(), record.getChangedFields(), record.getLastUptime());
            record.resetChangedFields();
            record.setDbState(DbState.EXIST);
        });

        if (mongodb.getRecordStatus())
        {
            try
            {
                CacheStats stats = cached.stats();
                LOGGER.info("[Cache],table={},size={},total={},hit={},hitRate={},miss={},missRate={},loadAvg={},eviction={}", this.name,
                        cached.estimatedSize(), stats.requestCount(), stats.hitCount(), stats.hitRate(), stats.missCount(), stats.missRate(),
                        stats.averageLoadPenalty(), stats.evictionCount());
            }
            catch (Exception e)
            {
                LOGGER.error("log cache stats failed, table name is {}", name, e);
            }
        }
        return flushingChanged.size() + flushingRemoved.size();
    }

    @Override
    public void clearFlush()
    {
        flushingChanged.clear();
        flushingRemoved.clear();
        isFlushing = false;
    }

    @Override
    public void reset()
    {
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
        mongodb.flushHotKeysV2(name, getKey2changeTime(), this.getClass());
    }

    public void flushHotKeysV1()
    {
        ArrayList<Object> hotKeys = new ArrayList<>(cached.asMap().keySet());
        if (!hotKeys.isEmpty())
        {
            mongodb.flushHotKeysV1(name, hotKeys);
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
        @SuppressWarnings("unchecked") Set<Object> hotKeys = (Set<Object>)mongodb.loadHotKeysV2(name, this.getClass());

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
        mongodb.getDatabase().getCollection(name).createIndex(Indexes.ascending(indexFieldName));
    }

    public void setMaxCacheSize(int maxCacheSize)
    {
        cached.policy().eviction().ifPresent(eviction -> eviction.setMaximum(maxCacheSize));
    }

    public void setExpireAfterAccess(long duration, TimeUnit unit)
    {
        cached.policy().expireAfterAccess().ifPresent(expire -> expire.setExpiresAfter(duration, unit));
    }
}
