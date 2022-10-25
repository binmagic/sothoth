package sothoth.ocean.tablemodel;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheStats;
import meta.common.util.concurrent.ConcurrentHashSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.ocean.base.Bean;
import sothoth.ocean.base.Utils;
import sothoth.ocean.db.OceanDb;
import sothoth.ocean.db.OceanDbEnum;
import sothoth.ocean.db.mongodb.MongodbOceanDb;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public abstract class MongodbTable<K, V> extends FlushableTable<K, V>
{
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    private final Cache<K, Record<K, V>> cached;
    private final AtomicLong nextKey = new AtomicLong();

    private ConcurrentHashMap<K, Record<K, V>> changed;
    private ConcurrentHashSet<K> removed;
    private ConcurrentHashMap<K, Record<K, V>> flushingChanged;
    private ConcurrentHashSet<K> flushingRemoved;
    private long flushingNextKey = 0;
    private volatile boolean isFlushing = false;
    private MongodbOceanDb oceanDb;

    protected MongodbTable(int id, String name, String lockName)
    {
        this(id, name, lockName, 1000, 60);
    }

    protected MongodbTable(int id, String name, String lockName, int localCacheSize)
    {
        this(id, name, lockName, localCacheSize, 60);
    }

    protected MongodbTable(int id, String name, String lockName, int localCacheSize, int expireMinutes)
    {
        super(id, name, lockName);
        oceanDb = (MongodbOceanDb)OceanDb.getIns(OceanDbEnum.MONGODB);
        CacheBuilder<Object, Object> cacheBuilder =
            CacheBuilder.newBuilder().concurrencyLevel(256).maximumSize(localCacheSize).expireAfterAccess(expireMinutes, TimeUnit.MINUTES);
        if (oceanDb.getRecordStatus())
        {
            cached = cacheBuilder.recordStats().build();
        }
        else
        {
            cached = cacheBuilder.build();
        }
        changed = Utils.newConcurrentHashMap();
        removed = Utils.newConcurrentHashSet();
        flushingChanged = Utils.newConcurrentHashMap();
        flushingRemoved = Utils.newConcurrentHashSet();
        try
        {
            nextKey.set(oceanDb.getNextKey(id));
            flushingNextKey = nextKey.get();
        }
        catch (Exception e)
        {
            LOGGER.error("", e);
            throw new RuntimeException("init next key error:tableId=" + id);
        }
    }

    public long getCacheSize()
    {
        return cached.size();
    }

    @Override
    @SuppressWarnings("unchecked")
    public K nextKey()
    {
        long next = nextKey.getAndIncrement();
        return (K)(Long)((next << 12) + TableManager.getInstance().getDatabaseId());
    }

    @Override
    protected Record<K, V> findRecord(K key, boolean withLock)
    {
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
            return null;
        }

        // Octets value = oceanDb.find(id, marshalKey(key));
        V value = oceanDb.find(name, getKeyName(), key, getValueClass());
        if (value == null)
        {
            return null;
        }
        // 执行copy是为了在Bean发生嵌套的时候，给内部的Bean的field字段赋值。field字段在以反射方式序列化的时候没有赋值
        // 比如BeanA里面有一个map，map的值是BeanB，调用copy是为了给BeanB的field字段赋值。
        //        if (value instanceof Bean)
        //        {
        //            value = (V)((Bean)value).copy();
        //        }
        value = copyBeanValue(value);
        // record = new Record<>(this, key, unmarshalValue(value));
        record = new Record<>(this, key, value);
        cached.put(key, record);
        return record;
    }

    protected V copyBeanValue(V value)
    {
        return value;
    }

    @Override
    protected Record<K, V> findRecordInCache(K key)
    {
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
        changed.remove(key);
        removed.add(key);
    }

    @Override
    protected void putRecord(Record<K, V> record)
    {
        K key = record.getKey();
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
        //        for (K key : flushingRemoved)
        //        {
        //            oceanDb.remove(id, marshalKey(key));
        //        }
        flushingRemoved.forEach(key -> oceanDb.remove(name, keyName, key));

        //        for (Map.Entry<K, Record<K, V>> entry : flushingChanged.entrySet())
        //        {
        //            oceanDb.put(id, marshalKey(entry.getKey()), marshalValue(entry.getValue().getValue()));
        //        }

        flushingChanged.values().forEach(record -> oceanDb.put(name, keyName, record.getKey(), record.getValue()));

        if (oceanDb.getRecordStatus())
        {
            try
            {
                CacheStats stats = cached.stats();
                LOGGER.info("[Cache],table={},size={},total={},hit={},hitRate={},miss={},missRate={},loadAvg={},eviction={}", this.name, cached.size(),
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
}
