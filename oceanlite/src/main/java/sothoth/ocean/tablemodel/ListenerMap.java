package sothoth.ocean.tablemodel;

import sothoth.ocean.base.Change;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

final class ListenerMap<K, V>
{
    private final Map<String, Set<Listener<K, V>>> listeners = new HashMap<>();
    private final Lock lock = new ReentrantLock();
    private volatile Map<String, Set<Listener<K, V>>> listenersCopy = null;

    public void addListener(String fieldName, Listener<K, V> listener)
    {
        lock.lock();
        try
        {
            Set<Listener<K, V>> listenerSet = listeners.get(fieldName);
            if (listenerSet == null)
            {
                listenerSet = new HashSet<>();
                listeners.put(fieldName, listenerSet);
            }

            if (listenerSet.add(listener))
            {
                copyListeners();
            }
        }
        finally
        {
            lock.unlock();
        }
    }

    public boolean removeListener(String fieldName, Listener<K, V> listener)
    {
        lock.lock();
        try
        {
            Set<Listener<K, V>> listenerSet = listeners.get(fieldName);
            if (listenerSet != null && listenerSet.remove(listener))
            {
                if (listenerSet.isEmpty())
                {
                    listeners.remove(fieldName);
                }

                copyListeners();
                return true;
            }
            return false;
        }
        finally
        {
            lock.unlock();
        }
    }

    public boolean haveListener(String fieldName)
    {
        Map<String, Set<Listener<K, V>>> copy = listenersCopy;
        return copy != null && copy.containsKey(fieldName);
    }

    public boolean isEmpty()
    {
        return listenersCopy == null;
    }

    void notifyAdd(Record<K, V> record)
    {
        for (Set<Listener<K, V>> listenerSet : listenersCopy.values())
        {
            for (Listener<K, V> listener : listenerSet)
            {
                try
                {
                    listener.onAdded(record.getKey(), record.getValue(), record.getTable().getName());
                }
                catch (Throwable e)
                {
                    e.printStackTrace();
                }
            }
        }
    }

    void notifyRemove(Record<K, V> record)
    {
        for (Set<Listener<K, V>> listenerSet : listenersCopy.values())
        {
            for (Listener<K, V> listener : listenerSet)
            {
                try
                {
                    listener.onRemoved(record.getKey(), record.getTable().getName());
                }
                catch (Throwable e)
                {
                    e.printStackTrace();
                }
            }
        }
    }

    void notifyReplace(Record<K, V> record)
    {
        for (Set<Listener<K, V>> listenerSet : listenersCopy.values())
        {
            for (Listener<K, V> listener : listenerSet)
            {
                try
                {
                    listener.onReplace(record.getKey(), record.getValue(), record.getTable().getName());
                }
                catch (Throwable e)
                {
                    e.printStackTrace();
                }
            }
        }
    }

    void notifyChange(Record<K, V> record)
    {
        Set<Listener<K, V>> listenerSet = listenersCopy.get("value");
        if (listenerSet == null)
        {
            return;
        }

        for (Listener<K, V> listener : listenerSet)
        {
            try
            {
                listener.onChanged(record.getKey(), record.getValue(), "value", null, record.getTable().getName());
            }
            catch (Throwable e)
            {
                e.printStackTrace();
            }
        }
    }

    void notifyFieldChange(Record<K, V> record, String fieldName, Change change)
    {
        Set<Listener<K, V>> listenerSet = listenersCopy.get(fieldName);
        if (listenerSet == null)
        {
            return;
        }

        for (Listener<K, V> listener : listenerSet)
        {
            listener.onChanged(record.getKey(), record.getValue(), fieldName, change, record.getTable().getName());
        }
    }

    private void copyListeners()
    {
        Map<String, Set<Listener<K, V>>> copy = null;
        if (!listeners.isEmpty())
        {
            copy = new HashMap<String, Set<Listener<K, V>>>();
            for (Map.Entry<String, Set<Listener<K, V>>> entry : listeners.entrySet())
            {
                copy.put(entry.getKey(), new HashSet<Listener<K, V>>(entry.getValue()));
            }
        }
        listenersCopy = copy;
    }
}
