package sothoth.ocean.tablemodel;

import com.github.benmanes.caffeine.cache.stats.CacheStats;
import meta.common.io.Octets;
import meta.common.util.Pair;
import meta.common.util.TimeUtils;
import meta.common.util.concurrent.ConcurrentHashSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.ocean.base.DbState;
import sothoth.ocean.base.Utils;
import sothoth.ocean.db.OceanDb;
import sothoth.ocean.db.OceanDbEnum;
import sothoth.ocean.db.pagefile.FileOceanDb;
import sothoth.ocean.util.UnitaryCache;
import sothoth.ocean.util.UnitaryCacheBuilder;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public abstract class FileTable<K, V> extends FlushableTable<K, V>
{
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    private final UnitaryCache<K, Record<K, V>> cached;
    private final AtomicLong nextKey = new AtomicLong();

    private ConcurrentHashMap<K, Record<K, V>> changed;
    private ConcurrentHashSet<K> removed;
    private ConcurrentHashMap<K, Record<K, V>> flushingChanged;
    private ConcurrentHashSet<K> flushingRemoved;
    private long flushingNextKey = 0;
    private volatile boolean isFlushing = false;
    private final FileOceanDb oceanDb;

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
        oceanDb = (FileOceanDb)OceanDb.getIns(OceanDbEnum.FILE);

        UnitaryCacheBuilder<K, Record<K, V>> unitaryCacheBuilder = new UnitaryCacheBuilder<>();
        unitaryCacheBuilder.setMainCacheMaximumSize(localCacheSize).setMainCacheExpireAfterAccess(expireMinutes, TimeUnit.MINUTES)
                .setMainCacheRecordStats(oceanDb.getRecordStatus());
        unitaryCacheBuilder.setNullCacheMaximumSize(localCacheSize).setNullCacheExpireAfterAccess(expireMinutes, TimeUnit.MINUTES);
        cached = unitaryCacheBuilder.build();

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
        return cached.estimatedSize();
    }

    @Override
    public Long nextKey()
    {
        long next = nextKey.getAndIncrement();
        return (next << 12) + tableManager.getDatabaseId();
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
            cached.put(key, null);
            return null;
        }

        record = new Record<>(this, key, unmarshalValue(value), DbState.EXIST);
        cached.put(key, record);
        return record;
    }

    @Override
    protected Record<K, V> findRecordInCache(K key)
    {
        if (cached.isCachedNull(key))
        {
            return null;
        }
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
        cached.put(key, null);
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
    public int flush() throws Exception
    {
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
        return flushingRemoved.size() + flushingChanged.size();
    }

    @Override
    public void clearFlush()
    {
        flushingChanged = Utils.newConcurrentHashMap();
        flushingRemoved = Utils.newConcurrentHashSet();
        isFlushing = false;
    }

    @Override
    public void flushHotKeys()
    {
        flushHotKeysV2();
    }

    private void flushHotKeysV1()
    {
        List<K> hotKeys = new ArrayList<>(cached.asMap().keySet());

        final File file = new File(System.getProperty("user.dir") + File.separator + "_hotKeys_" + File.separator + name);
        if (!file.getParentFile().exists())
        {
            file.getParentFile().mkdirs();
        }
        if (file.exists())
        {
            file.delete();
        }
        try
        {
            file.createNewFile();
            ObjectOutputStream os = new ObjectOutputStream(new FileOutputStream(file));
            os.writeObject(hotKeys);
            os.close();
        }
        catch (IOException e)
        {
            e.printStackTrace();
        }

        LOGGER.debug("table {} flush {} hot keys:{}...", name, hotKeys.size(), hotKeys.subList(0, Math.min(hotKeys.size(), 10)));
    }

    Comparator<Pair<K, Long>> comparator = new Comparator<>()
    {
        @Override
        public int compare(Pair<K, Long> o1, Pair<K, Long> o2)
        {
            return (int)(o2.getValue() - o1.getValue());
        }
    };

    private void flushHotKeysV2()
    {
        Map<K, Long> key2changeTime = getKey2changeTime();
        if (key2changeTime.isEmpty())
        {
            return;
        }
        try
        {

            final File file = new File(System.getProperty("user.dir") + File.separator + "_keyAndUpdateTime_" + File.separator + name);
            if (!file.getParentFile().exists())
            {
                file.getParentFile().mkdirs();
            }
            ArrayList<Pair<K, Long>> keyAndUpdateTimes = new ArrayList<>(key2changeTime.size());
            int index = 0;
            if (file.exists())
            {
                ObjectInputStream is = new ObjectInputStream(new FileInputStream(file));
                ArrayList<Pair<K, Long>> keyAndUpdateTimesInFile = (ArrayList<Pair<K, Long>>)is.readObject();
                index = Collections.binarySearch(keyAndUpdateTimesInFile,
                        new Pair<>(null, TimeUtils.timeMills() - hotspotManger.getUpdateTime(name)), comparator);
                index = index < 0 ? -1 - index : index;
                for (int i = 0; i < index; i++)
                {
                    if (!key2changeTime.containsKey(keyAndUpdateTimesInFile.get(i).getKey()))
                    {
                        keyAndUpdateTimes.add(keyAndUpdateTimesInFile.get(i));
                    }
                }
                file.delete();
            }
            for (Map.Entry<K, Long> entry : key2changeTime.entrySet())
            {
                keyAndUpdateTimes.add(new Pair<>(entry.getKey(), entry.getValue()));
            }
            keyAndUpdateTimes.sort(comparator);
            file.createNewFile();
            ObjectOutputStream os = new ObjectOutputStream(new FileOutputStream(file));
            os.writeObject(keyAndUpdateTimes);
            os.close();

            LOGGER.debug("table {} flush {}", name, keyAndUpdateTimes.size());
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }

    @Override
    public void loadHotKeys()
    {
        loadHotKeysV2();

    }

    public void loadHotKeysV1()
    {
        try
        {
            final File file = new File(System.getProperty("user.dir") + File.separator + "_hotKeys_" + File.separator + "table1");
            if (!file.exists())
            {
                return;
            }
            ObjectInputStream is = new ObjectInputStream(new FileInputStream(file));
            @SuppressWarnings("unchecked") List<K> hotKeys = (ArrayList<K>)is.readObject();
            hotKeys.parallelStream().forEach(this::getNoLock);
            LOGGER.debug("table {} load {} hot keys:{}...", name, hotKeys.size(), hotKeys.subList(0, Math.min(hotKeys.size(), 10)));
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }

    }

    public void loadHotKeysV2()
    {
        try
        {
            final File file = new File(System.getProperty("user.dir") + File.separator + "_keyAndUpdateTime_" + File.separator + name);
            if (!file.exists())
            {
                return;
            }
            ObjectInputStream is = new ObjectInputStream(new FileInputStream(file));
            ArrayList<Pair<K, Long>> keyAndUpdateTimesInFile = (ArrayList<Pair<K, Long>>)is.readObject();
            int index = Collections.binarySearch(keyAndUpdateTimesInFile,
                    new Pair<>(null, TimeUtils.timeMills() - hotspotManger.getUpdateTime(name)), comparator);
            index = index < 0 ? -1 - index : index;
            keyAndUpdateTimesInFile.subList(0, index).parallelStream().forEach(kv -> getNoLock(kv.getKey()));
            LOGGER.debug("table {} load {} hot keys:{}...", name, index);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }

    }
}
