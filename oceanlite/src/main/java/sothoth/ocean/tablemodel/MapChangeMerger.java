package sothoth.ocean.tablemodel;

import sothoth.ocean.base.change.MapChange;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class MapChangeMerger
{
    private final Map<Object, Object> added = new HashMap<>();
    private final Set<Object> removed = new HashSet<>();

    MapChangeMerger(MapChange<?, ?> mapChange)
    {
        merge(mapChange);
    }

    void merge(MapChange<?, ?> mapChange)
    {
        added.putAll(mapChange.getAdded());
        removed.removeAll(mapChange.getAdded().keySet());

        added.putAll(mapChange.getChanged());
        removed.removeAll(mapChange.getChanged().keySet());

        for (Object key : mapChange.getRemoved().keySet())
        {
            added.remove(key);
            removed.add(key);
        }
    }

    public Map<Object, Object> getAdded()
    {
        return added;
    }

    public Set<Object> getRemoved()
    {
        return removed;
    }
}
