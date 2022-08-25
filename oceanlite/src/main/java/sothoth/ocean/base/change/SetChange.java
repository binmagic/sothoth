package sothoth.ocean.base.change;

import sothoth.ocean.base.Change;
import sothoth.ocean.base.LogNotify;

import java.util.HashSet;
import java.util.Set;

public final class SetChange<V> extends Change
{
    private Set<V> added = new HashSet<>();
    private Set<V> removed = new HashSet<>();
    private Set<V> changed = new HashSet<>();
    private Set<V> old = new HashSet<>();

    public void logAdd(V value)
    {
        if (!this.removed.remove(value))
        {
            this.added.add(value);
        }

        this.changed.remove(value);
    }

    public void logRemove(V value)
    {
        if (!this.added.remove(value))
        {
            this.removed.add(value);

            if (!this.old.contains(value))
            {
                this.old.add(value);
            }
        }

        this.changed.remove(value);
    }

    public Set<V> getOld()
    {
        return old;
    }

    public Set<V> getAdded()
    {
        return added;
    }

    public Set<V> getRemoved()
    {
        return removed;
    }

    public boolean isEmpty()
    {
        return added.isEmpty() && removed.isEmpty() && changed.isEmpty();
    }

    public boolean isSetChanged()
    {
        return !added.isEmpty() || !removed.isEmpty() || !changed.isEmpty();
    }

    public void clear()
    {
        added.clear();
        removed.clear();
        old.clear();
    }

    @SuppressWarnings("unchecked")
    @Override
    public void collect(LogNotify logNotify)
    {
        logNotify.pop();
        if (logNotify.isLast())
        {
            merge(logNotify.getChange());
        }
        else
        {
            this.changed.add((V)logNotify.last().getParent());
        }
    }

    @Override
    public Change newInstance()
    {
        return new SetChange<V>();
    }

    private void merge(Change change)
    {
        @SuppressWarnings("unchecked") SetChange<V> setChange = (SetChange<V>)change;

        for (V v : setChange.added)
        {
            logAdd(v);
        }

        for (V v : setChange.removed)
        {
            logRemove(v);
        }

        changed.addAll(setChange.changed);
    }
}
