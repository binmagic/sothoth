package sothoth.ocean.base.change;

import sothoth.ocean.base.Change;
import sothoth.ocean.base.Field;
import sothoth.ocean.base.LogNotify;

import java.util.HashMap;
import java.util.Map;

public final class MapChange<K, V> extends Change
{
    private final Map<K, V> added = new HashMap<>();
    private final Map<K, V> removed = new HashMap<>();
    private final Map<K, V> changed = new HashMap<>();
    private final Map<K, V> old = new HashMap<>();

    public MapChange()
    {
    }

    public Map<K, V> getAdded()
    {
        return added;
    }

    public Map<K, V> getOld()
    {
        return old;
    }

    public Map<K, V> getRemoved()
    {
        return removed;
    }

    public Map<K, V> getChanged()
    {
        return this.changed;
    }

    public boolean isMapChanged()
    {
        return !added.isEmpty() || !removed.isEmpty() || !changed.isEmpty();
    }

    public void clear()
    {
        this.added.clear();
        this.removed.clear();
        this.changed.clear();
        this.old.clear();
    }

    public void logRemove(K key, V value)
    {
        if (this.added.remove(key) == null)
        {
            this.removed.put(key, value);

            if (!this.old.containsKey(key))
            {
                this.old.put(key, value);
            }
        }
        this.changed.remove(key);
    }

    public void logPut(K key, V origin, V value)
    {
        if (this.removed.containsKey(key))
        {
            this.removed.remove(key);

            if (value == this.old.get(key))
            {
                this.old.remove(key);
                return;
            }

            this.changed.put(key, value);
            return;
        }

        if (origin == null)
        {
            this.added.put(key, value);
            this.changed.remove(key);
            return;
        }

        this.changed.put(key, value);
        if (!this.old.containsKey(key))
        {
            this.old.put(key, origin);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public void collect(LogNotify logNotify)
    {
        Field field = logNotify.pop();
        if (logNotify.isLast())
        {
            this.merge((Change)logNotify.getChange());
        }
        else
        {
            K key = (K)field.getExtra();
            if (key == null)
            {
                throw new NullPointerException();
            }
            if (!this.added.containsKey(key) && !this.removed.containsKey(key))
            {
                this.changed.put(key, (V)logNotify.last().getParent());
            }
        }
    }

    @Override
    public Change newInstance()
    {
        return new MapChange<K, V>();
    }

    private void merge(Change change)
    {
        @SuppressWarnings("unchecked") MapChange<K, V> another = (MapChange<K, V>)change;
        for (Map.Entry<K, V> e : another.added.entrySet())
        {
            this.logPut(e.getKey(), null, e.getValue());
        }
        for (Map.Entry<K, V> e : another.removed.entrySet())
        {
            this.logRemove(e.getKey(), e.getValue());
        }
        for (Map.Entry<K, V> e : another.changed.entrySet())
        {
            this.logPut(e.getKey(), another.old.get(e.getKey()), e.getValue());
        }
    }
}
