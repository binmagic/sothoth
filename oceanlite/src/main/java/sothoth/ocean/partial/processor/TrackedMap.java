package sothoth.ocean.partial.processor;

import sothoth.ocean.repository.PartialUpdate;

import java.util.HashMap;
import java.util.Map;

public class TrackedMap<K, V, P>
{
    protected final String path;
    protected final PartialUpdate<?> update;

    private final Map<K, P> map = new HashMap<>();

    public TrackedMap(String path, PartialUpdate<?> update)
    {
        this.path = path;
        this.update = update;
    }

    public P get(K key)
    {
        if (!map.containsKey(key))
        {
            map.put(key, newInstance(key));
        }
        return map.get(key);
    }

    protected P newInstance(K key)
    {
        throw new RuntimeException("Not implemented");
    }

    public void put(K key, V value)
    {
        update.set(PathBuilder.buildPath(path, String.valueOf(key)), value);
    }

    public void remove(K key)
    {
        update.del(PathBuilder.buildPath(path, String.valueOf(key)));
    }

    public void clear()
    {
        update.del(PathBuilder.buildPath(path));
    }

    public void putAll(Map<K, V> map)
    {
        for (Map.Entry<K, V> entry : map.entrySet())
        {
            put(entry.getKey(), entry.getValue());
        }
    }
}