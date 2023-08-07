package sothoth.ocean.transaction.log;

import sothoth.ocean.base.Change;
import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;
import sothoth.ocean.base.change.MapChange;
import sothoth.ocean.transaction.Transaction;

import java.util.AbstractCollection;
import java.util.AbstractSet;
import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * 猜想：当一个Field的数据类型是Map的时候，对它进行修改时使用的Log
 */
public final class LogMap<K, V> implements Map<K, V>
{
    private final Field field;
    private final Map<K, V> wrapped;

    public LogMap(Field field, Map<K, V> wrapped)
    {
        this.field = field;
        this.wrapped = wrapped;
    }

    @Override
    public void clear()
    {
        for (Map.Entry<K, V> entry : wrapped.entrySet())
        {
            beforeRemove(entry.getKey(), entry.getValue());
        }
        wrapped.clear();
    }

    @Override
    public boolean containsKey(Object key)
    {
        return wrapped.containsKey(key);
    }

    @Override
    public boolean containsValue(Object value)
    {
        return wrapped.containsValue(value);
    }

    private abstract class WrapEntryIt<E> implements Iterator<E>
    {
        private final Iterator<Entry<K, V>> it;
        private WrapEntry current = new WrapEntry();

        WrapEntryIt()
        {
            this.it = wrapped.entrySet().iterator();
        }

        @Override
        public void remove()
        {
            beforeRemove(current.getKey(), current.getValue());
            it.remove();
        }

        @Override
        public boolean hasNext()
        {
            return it.hasNext();
        }

        Entry<K, V> nextEntry()
        {
            //current.setEntry(it.next());
            current = new WrapEntry(it.next());
            return current;
        }
    }

    private Iterator<Entry<K, V>> newEntryIterator()
    {
        return new WrapEntryIt<Entry<K, V>>()
        {
            @Override
            public Entry<K, V> next()
            {
                return nextEntry();
            }
        };
    }

    final class WrapEntry implements Map.Entry<K, V>
    {
        private Map.Entry<K, V> e;

        WrapEntry()
        {
        }

        WrapEntry(Map.Entry<K, V> e)
        {
            this.e = e;
        }

        public void setEntry(Map.Entry<K, V> e)
        {
            this.e = e;
        }

        @Override
        public boolean equals(Object obj)
        {
            return e.equals(obj);
        }

        @Override
        public K getKey()
        {
            return e.getKey();
        }

        @Override
        public V getValue()
        {
            return e.getValue();
        }

        @Override
        public int hashCode()
        {
            return e.hashCode();
        }

        @Override
        public V setValue(V value)
        {
            if (null == value)
            {
                throw new NullPointerException();
            }

            Transaction.setField(value, field);
            V origin = e.setValue(value);
            afterPut(e.getKey(), origin, value);
            return origin;
        }
    }

    private final class EntrySet extends AbstractSet<Map.Entry<K, V>>
    {
        @Override
        public Iterator<Map.Entry<K, V>> iterator()
        {
            return LogMap.this.newEntryIterator();
        }

        @Override
        public boolean contains(Object o)
        {
            return LogMap.this.wrapped.entrySet().contains(o);
        }

        @Override
        public int size()
        {
            return LogMap.this.wrapped.entrySet().size();
        }

        @Override
        public boolean remove(Object o)
        {
            throw new UnsupportedOperationException();
        }

        @Override
        public void clear()
        {
            LogMap.this.clear();
        }
    }

    private EntrySet esview;

    @Override
    public Set<Map.Entry<K, V>> entrySet()
    {
        if (esview == null)
        {
            esview = new EntrySet();
        }
        return esview;
    }

    @Override
    public V get(Object key)
    {
        return wrapped.get(key);
    }

    @Override
    public int hashCode()
    {
        return wrapped.hashCode();
    }

    @Override
    public boolean equals(Object obj)
    {
        return wrapped.equals(obj);
    }

    @Override
    public boolean isEmpty()
    {
        return wrapped.isEmpty();
    }

    private Iterator<K> newKeyIterator()
    {
        return new WrapEntryIt<K>()
        {
            @Override
            public K next()
            {
                return nextEntry().getKey();
            }
        };
    }

    private final class KeySet extends AbstractSet<K>
    {
        @Override
        public Iterator<K> iterator()
        {
            return LogMap.this.newKeyIterator();
        }

        @Override
        public int size()
        {
            return LogMap.this.size();
        }

        @Override
        public boolean contains(Object o)
        {
            return LogMap.this.containsKey(o);
        }

        @Override
        public boolean remove(Object o)
        {
            return LogMap.this.remove(o) != null;
        }

        @Override
        public void clear()
        {
            LogMap.this.clear();
        }
    }

    private KeySet ksview;

    @Override
    public Set<K> keySet()
    {
        if (ksview == null)
        {
            ksview = new KeySet();
        }
        return ksview;
    }

    @Override
    public V put(K key, V value)
    {
        if (null == value || null == key)
        {
            throw new NullPointerException();
        }
        if (java.util.Objects.equals(wrapped.get(key), value))
        {
            return value;
        }
        V origin = wrapped.put(key, value);
        afterPut(key, origin, value);
        return origin;
    }

    @Override
    public void putAll(Map<? extends K, ? extends V> m)
    {
        for (Map.Entry<? extends K, ? extends V> e : m.entrySet())
        {
            this.put(e.getKey(), e.getValue());
        }
    }

    @Override
    public V remove(Object arg0)
    {
        V v = wrapped.remove(arg0);
        if (null != v)
        {
            @SuppressWarnings("unchecked") K key = (K)arg0;
            afterRemove(key, v);
        }
        return v;
    }

    @Override
    public int size()
    {
        return wrapped.size();
    }

    private Iterator<V> newValueIterator()
    {
        return new WrapEntryIt<V>()
        {
            @Override
            public V next()
            {
                return nextEntry().getValue();
            }
        };
    }

    private final class Values extends AbstractCollection<V>
    {
        @Override
        public Iterator<V> iterator()
        {
            return LogMap.this.newValueIterator();
        }

        @Override
        public int size()
        {
            return LogMap.this.size();
        }

        @Override
        public boolean contains(Object o)
        {
            return LogMap.this.containsValue(o);
        }

        @Override
        public void clear()
        {
            LogMap.this.clear();
        }
    }

    private Values vsview;

    @Override
    public Collection<V> values()
    {
        if (vsview == null)
        {
            vsview = new Values();
        }
        return vsview;
    }

    @Override
    public String toString()
    {
        return wrapped.toString();
    }

    @SuppressWarnings("unchecked")
    private MapLog getLog()
    {
        Transaction transaction = Transaction.current();
        Log log = transaction.getLog(this.field);
        if (log == null)
        {
            log = new MapLog();
            transaction.addLog(this.field, log);
        }
        return (MapLog)log;
    }

    private void beforeRemove(K key, V value)
    {
        Transaction.setField(value, null);
        getLog().change.logRemove(key, value);
    }

    void afterRemove(K key, V value)
    {
        getLog().change.logRemove(key, value);
        Transaction.setField(value, null);
    }

    private void afterPut(K key, V origin, V value)
    {
        getLog().change.logPut(key, origin, value);

        if (null != origin)
        {
            Transaction.setField(origin, null);
        }

        Transaction.setField(value, new Field(field.getParent(), field.getFieldName(), key));
    }

    public final class MapLog implements Log
    {
        MapChange<K, V> change = new MapChange<K, V>();

        @Override
        public void commit()
        {
            if (change.isMapChanged())
            {
                field.notifyLog(this);
            }
        }

        @Override
        public void rollback()
        {
            for (K k : change.getAdded().keySet())
            {
                wrapped.remove(k);
            }
            wrapped.putAll(change.getRemoved());
            wrapped.putAll(change.getChanged());
            wrapped.putAll(change.getOld());
            change.clear();
        }

        @Override
        public Change getChange()
        {
            return change;
        }

        public Map<K, V> getWrapped()
        {
            return wrapped;
        }
    }
}
