package sothoth.ocean.util;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Policy;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import org.checkerframework.checker.index.qual.NonNegative;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.checkerframework.checker.nullness.qual.PolyNull;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;

public class UnitaryCache<K, V> implements Cache<K, V>
{

    private static final Object NULL = new Object();
    private final Cache<K, V> mainCached;
    private final Cache<K, Object> nullCached;

    public UnitaryCache(Cache<K, V> mainCached, Cache<K, Object> nullCached)
    {
        this.mainCached = mainCached;
        this.nullCached = nullCached;
    }

    /**
     * when {@link #put(K, V)}  null value in the cache sometime before, then {@link #isCachedNull(K)}return true
     *
     * @param key the key with which the specified value is to be associated
     */
    public boolean isCachedNull(K key)
    {
        return nullCached.getIfPresent(key) == NULL;
    }

    @Override
    public @Nullable V getIfPresent(K key)
    {
        return mainCached.getIfPresent(key);
    }

    @Override
    public @PolyNull V get(K key, Function<? super K, ? extends @PolyNull V> mappingFunction)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public Map<K, V> getAllPresent(Iterable<? extends K> keys)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public Map<K, V> getAll(Iterable<? extends K> keys, Function<? super Set<? extends K>, ? extends Map<? extends K, ? extends V>> mappingFunction)
    {
        throw new UnsupportedOperationException();
    }

    /**
     * value can be null, then {@link #isCachedNull(K)}} about the key  return true
     *
     * @param key the key with which the specified value is to be associated
     * @param value value to be associated with the specified key
     */
    @Override
    public void put(K key, V value)
    {
        if (value == null)
        {
            nullCached.put(key, NULL);
            mainCached.invalidate(key);
        }
        else
        {
            nullCached.invalidate(key);
            mainCached.put(key, value);
        }
    }

    @Override
    public void putAll(Map<? extends K, ? extends V> map)
    {
        map.forEach(this::put);
    }

    @Override
    public void invalidate(K key)
    {
        mainCached.invalidate(key);
        nullCached.invalidate(key);
    }

    @Override
    public void invalidateAll(Iterable<? extends K> keys)
    {
        mainCached.invalidateAll(keys);
        nullCached.invalidateAll(keys);
    }

    @Override
    public void invalidateAll()
    {
        mainCached.invalidateAll();
        nullCached.invalidateAll();
    }

    @Override
    public @NonNegative long estimatedSize()
    {
        return mainCached.estimatedSize() + nullCached.estimatedSize();
    }

    @Override
    public CacheStats stats()
    {
        return mainCached.stats().plus(nullCached.stats());
    }

    @Override
    public ConcurrentMap<K, V> asMap()
    {
        return mainCached.asMap();
    }

    @Override
    public void cleanUp()
    {
        mainCached.cleanUp();
        nullCached.cleanUp();
    }

    @Override
    public Policy<K, V> policy()
    {
        return mainCached.policy();
    }
}
