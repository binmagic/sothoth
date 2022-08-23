package ocean.tablemodel;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheStats;
import common.ConcurrentHashSet;
import common.Octets;
import ocean.base.Utils;
import ocean.db.OceanDb;
import ocean.db.OceanDbEnum;
import org.apache.log4j.Logger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public abstract class FileTable<K, V> extends Table<K, V>
{
    @SuppressWarnings("checkstyle:ConstantName")
    private static final Logger logger = Logger.getLogger("ocean");
    private final Cache<K, Record<K, V>> cached;
    private final AtomicLong nextKey = new AtomicLong();

    private ConcurrentHashMap<K, Record<K, V>> changed;
    private ConcurrentHashSet<K> removed;
    private ConcurrentHashMap<K, Record<K, V>> flushingChanged;
    private ConcurrentHashSet<K> flushingRemoved;
    private long flushingNextKey = 0;
    private volatile boolean isFlushing = false;
    private OceanDb oceanDb;

    protected FileTable(int id, String name, String lockName)
    {
        this(id, name, lockName, 1000, 60);
    }

    protected FileTable(int id, String name, String lockName, int localCacheSize)
    {
        this(id, name, lockName, localCacheSize, 60);
    }

    protected FileTable(int id, String name, String lockName, int localCacheSize, int expireMinutes)
    {
        super(id, name, lockName);
        oceanDb = OceanDbEnum.FILE.oceanDb;
        CacheBuilder<Object, Object> cacheBuilder = CacheBuilder.newBuilder().concurrencyLevel(256).maximumSize(localCacheSize)
                                                            .expireAfterAccess(expireMinutes, TimeUnit.MINUTES);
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
            logger.error("", e);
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
        return (K)(Long)((next << 12) + TableManager.getInstance().getId());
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

        Octets value = oceanDb.find(id, marshalKey(key));
        if (value == null)
        {
            return null;
        }

        record = new Record<K, V>(this, key, unmarshalValue(value));
        cached.put(key, record);
        return record;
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
        K key = (K)record.getKey();
        cached.put(key, record);
        changed.put(key, record);
        removed.remove(key);
    }

    public boolean snapshot()
    {
        if (changed.isEmpty() && removed.isEmpty() && flushingNextKey == nextKey.get())
        {
            return false;
        }

        ConcurrentHashMap<K, Record<K, V>> tmpChanged = changed;
        final ConcurrentHashSet<K> tmpRemoved = removed;
        changed = flushingChanged;
        removed = flushingRemoved;
        flushingChanged = tmpChanged;
        flushingRemoved = tmpRemoved;
        flushingNextKey = nextKey.get();
        isFlushing = true;

        return true;
    }

    public void flush() throws Exception
    {
        // TODO： 这块完全可以改成成员变量， 并抽象出来
        //  ocean.db.OceanDb oceanDb = ocean.db.OceanDb.getIns();

        if (flushingNextKey != oceanDb.getNextKey(id))
        {
            oceanDb.setNextKey(id, flushingNextKey);
        }

        for (K key : flushingRemoved)
        {
            oceanDb.remove(id, marshalKey(key));
        }

        for (Map.Entry<K, Record<K, V>> entry : flushingChanged.entrySet())
        {
            oceanDb.put(id, marshalKey(entry.getKey()), marshalValue(entry.getValue().getValue()));
        }

        if (oceanDb.getRecordStatus())
        {
            try
            {
                CacheStats stats = cached.stats();
                logger.info(String.format("[Cache],table=%s,size=%s,total=%s,hit=%s,hitRate=%s,miss=%s,missRate=%s,loadAvg=%s,eviction=%s", this.name,
                        cached.size(), stats.requestCount(), stats.hitCount(), stats.hitRate(), stats.missCount(), stats.missRate(), stats.averageLoadPenalty(),
                        stats.evictionCount()));
            }
            catch (Exception e)
            {
                logger.error("log cache stats failed, table name " + name);
                e.printStackTrace();
            }
        }
    }

    public void clearFlush()
    {
        flushingChanged = Utils.newConcurrentHashMap();
        flushingRemoved = Utils.newConcurrentHashSet();
        isFlushing = false;
    }
}
