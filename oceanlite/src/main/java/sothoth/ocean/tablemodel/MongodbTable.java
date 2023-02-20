package sothoth.ocean.tablemodel;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import meta.common.util.concurrent.ConcurrentHashSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.ocean.base.DbState;
import sothoth.ocean.base.Utils;
import sothoth.ocean.db.OceanDb;
import sothoth.ocean.db.OceanDbEnum;
import sothoth.ocean.db.mongodb.MongodbOceanDb;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public abstract class MongodbTable<K, V> extends FlushableTable<K, V>
{
    private static final Object NULL = new Object();
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    private final Cache<K, Record<K, V>> cached;
    /**
     * 保存不存在的记录的缓存，减少查询数据库的次数
     */
    private final Cache<K, Object> nullCached;
    private final AtomicLong nextKey = new AtomicLong();

    private ConcurrentHashMap<K, Record<K, V>> changed;
    private ConcurrentHashSet<K> removed;
    private ConcurrentHashMap<K, Record<K, V>> flushingChanged;
    private ConcurrentHashSet<K> flushingRemoved;
    private long flushingNextKey = 0;
    private volatile boolean isFlushing = false;
    private final MongodbOceanDb oceanDb;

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
        Caffeine<Object, Object> caffeine = Caffeine.newBuilder().maximumSize(localCacheSize).expireAfterAccess(expireMinutes, TimeUnit.MINUTES);
        cached = oceanDb.getRecordStatus() ? caffeine.recordStats().build() : caffeine.build();
        nullCached = Caffeine.newBuilder().maximumSize(localCacheSize).expireAfterAccess(expireMinutes, TimeUnit.MINUTES).build();

        changed = Utils.newConcurrentHashMap();
        removed = Utils.newConcurrentHashSet();
        flushingChanged = Utils.newConcurrentHashMap();
        flushingRemoved = Utils.newConcurrentHashSet();
        nextKey.set(oceanDb.getNextKey(id));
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
        return (next << 12) + TableManager.getInstance().getDatabaseId();
    }

    @Override
    protected Record<K, V> findRecord(K key, boolean withLock, RecordDbState recordDbState)
    {
        if (nullCached.getIfPresent(key) == NULL)
        {
            return null;
        }
        Record<K, V> record = cached.getIfPresent(key);
        if (record != null)
        {
            if (isFlushing && flushingChanged.containsKey(key))
            {
                record = record.duplicate();
                if (withLock)
                {
                    cached.put(key, record);
                }
            }

            return record;
        }

        record = changed.get(key);
        if (record != null)
        {
            return record;
        }

        if (removed.contains(key))
        {
            return null;
        }

        record = flushingChanged.get(key);
        if (record != null)
        {
            record = record.duplicate();
            cached.put(key, record);
            return record;
        }

        if (flushingRemoved.contains(key))
        {
            if (recordDbState != null)
            {
                recordDbState.setDbState(DbState.NOT_EXIST);
            }
            return null;
        }

        V value = oceanDb.find(name, getKeyName(), key, getValueClass());
        if (value == null)
        {
            nullCached.put(key, NULL);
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

    /**
     * 这是专门提供给子类继承用的，对value的值进行某种调整
     */
    protected V regulateValue(V value)
    {
        return value;
    }

    protected V copy(V value)
    {
        return value;
    }

    @Override
    protected Record<K, V> findRecordInCache(K key)
    {
        if (nullCached.getIfPresent(key) == NULL)
        {
            // LOGGER.info("[快速失败生效][findRecordInCache]");
            return null;
        }
        // LOGGER.info("[快速失败没有生效][findRecordInCache]");
        Record<K, V> record = cached.getIfPresent(key);
        if (record != null)
        {
            if (isFlushing && flushingChanged.containsKey(key))
            {
                record = record.duplicate();
                cached.put(key, record);
            }

            return record;
        }

        record = changed.get(key);
        if (record != null)
        {
            return record;
        }

        if (removed.contains(key))
        {
            return null;
        }

        record = flushingChanged.get(key);
        if (record != null)
        {
            record = record.duplicate();
            cached.put(key, record);
            return record;
        }

        return null;
    }

    @Override
    protected void removeRecord(K key)
    {
        cached.invalidate(key);
        // 把被删除的记录放入空记录缓存
        nullCached.put(key, NULL);
        // LOGGER.info("[把被删除的记录放入空记录缓存]");
        changed.remove(key);
        removed.add(key);
    }

    @Override
    protected void putRecord(Record<K, V> record)
    {
        K key = record.getKey();
        // 从空记录缓存里移除加入的记录
        nullCached.invalidate(key);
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

        ConcurrentHashMap<K, Record<K, V>> tmpChanged = changed;
        changed = flushingChanged;
        flushingChanged = tmpChanged;

        ConcurrentHashSet<K> tmpRemoved = removed;
        removed = flushingRemoved;
        flushingRemoved = tmpRemoved;

        flushingNextKey = nextKey.get();
        isFlushing = true;

        return true;
    }

    @Override
    public void flush() throws Exception
    {
        if (flushingNextKey != oceanDb.getNextKey(id))
        {
            oceanDb.setNextKey(id, flushingNextKey);
        }
        final String keyName = getKeyName();
        flushingRemoved.forEach(key -> oceanDb.remove(name, keyName, key));
        flushingChanged.forEach((key, record) -> {
            // 这里需要复制一份，否则如果存储的时候，某个事务也在修改，会产生并发错误
            oceanDb.put(name, keyName, key, copy(record.getValue()), record.getDbState());
            // 曾经不存在的记录在交付给持久化层以后状态会发生变化，已经不能确保它一定不存在了
            if (record.getDbState() == DbState.NOT_EXIST)
            {
                record.setDbState(DbState.UNKNOWN);
            }
        });

        if (oceanDb.getRecordStatus())
        {
            try
            {
                CacheStats stats = cached.stats();
                LOGGER.info("[Cache],table={},size={},total={},hit={},hitRate={},miss={},missRate={},loadAvg={},eviction={}", this.name, cached.estimatedSize(),
                    stats.requestCount(), stats.hitCount(), stats.hitRate(), stats.missCount(), stats.missRate(), stats.averageLoadPenalty(), stats.evictionCount());
            }
            catch (Exception e)
            {
                LOGGER.error("log cache stats failed, table name " + name);
                e.printStackTrace();
            }
        }
    }

    protected String getKeyName()
    {
        return "_id";
    }

    protected abstract Class<V> getValueClass();

    @Override
    public void clearFlush()
    {
        flushingChanged = Utils.newConcurrentHashMap();
        flushingRemoved = Utils.newConcurrentHashSet();
        isFlushing = false;
    }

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
        nullCached.invalidate(key);
    }
}
