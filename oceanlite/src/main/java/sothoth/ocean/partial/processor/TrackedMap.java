package sothoth.ocean.partial.processor;

import sothoth.ocean.repository.PartialUpdate;

import java.util.HashMap;
import java.util.Map;

public class TrackedMap<K, V, PV>
{
    protected final String path;
    protected final PartialUpdate<?> update;

    private final Map<K, PV> map = new HashMap<>();

    public TrackedMap(String path, PartialUpdate<?> update)
    {
        this.path = path;
        this.update = update;
    }

    public PV get(K key)
    {
        if (!map.containsKey(key))
        {
            map.put(key, newInstance(key));
        }
        return map.get(key);
    }

    protected PV newInstance(K key)
    {
        throw new RuntimeException("Not implemented");
    }

    public void put(K key, Object value)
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

    public void putAll(Map<K, Object> map)
    {
        for (Map.Entry<K, Object> entry : map.entrySet())
        {
            put(entry.getKey(), entry.getValue());
        }
    }
}