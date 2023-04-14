package sothoth.ocean.util;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentMap;

import com.googlecode.concurrentlinkedhashmap.ConcurrentLinkedHashMap;

public class LRU<K, V> implements ConcurrentMap<K, V>
{
    private final ConcurrentLinkedHashMap<K, V> cache;

    public LRU(long capacity)
    {
        this(256, capacity);
    }

    public LRU(int concurrencyLevel, long capacity)
    {
        this.cache = new ConcurrentLinkedHashMap.Builder<K, V>().concurrencyLevel(concurrencyLevel).maximumWeightedCapacity(capacity).build();
    }

    public long capacity()
    {
        return cache.capacity();
    }

    @Override
    public V get(Object key)
    {
        return cache.get(key);
    }

    @Override
    public V put(K key, V value)
    {
        return cache.put(key, value);
    }

    @Override
    public boolean isEmpty()
    {
        return cache.isEmpty();
    }

    @Override
    public V putIfAbsent(K key, V value)
    {
        return cache.putIfAbsent(key, value);
    }

    @Override
    public V remove(Object key)
    {
        return cache.remove(key);
    }

    @Override
    public boolean remove(Object key, Object value)
    {
        return cache.remove(key, value);
    }

    @Override
    public V replace(K key, V value)
    {
        return cache.replace(key, value);
    }

    @Override
    public boolean replace(K key, V oldValue, V newValue)
    {
        return cache.replace(key, oldValue, newValue);
    }

    @Override
    public void clear()
    {
        cache.clear();
    }

    @Override
    public boolean containsKey(Object key)
    {
        return false;
    }

    @Override
    public boolean containsValue(Object value)
    {
        return cache.containsValue(value);
    }

    @Override
    public Set<java.util.Map.Entry<K, V>> entrySet()
    {
        return cache.entrySet();
    }

    @Override
    public Set<K> keySet()
    {
        return cache.keySet();
    }

    @Override
    public void putAll(Map<? extends K, ? extends V> m)
    {
        cache.putAll(m);
    }

    @Override
    public int size()
    {
        return cache.size();
    }

    @Override
    public Collection<V> values()
    {
        return cache.values();
    }
}
