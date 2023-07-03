package sothoth.ocean.tablemodel;

import meta.common.io.Octets;
import sothoth.ocean.Ocean;
import sothoth.ocean.base.Bean;

import java.util.Collection;

public abstract class OceanTable<K, V> implements Storage<K, V>
{
    private Table<K, V> innerTable;
    private int localCacheSize;

    protected OceanTable(int id, String name, String lockName, int localCacheSize, boolean isMemory)
    {
        this.localCacheSize = localCacheSize;
        if (isMemory)
        {
            innerTable = new MemoryTable<K, V>(id, name, lockName)
            {
                @Override
                public Octets marshalKey(K key)
                {
                    return OceanTable.this.marshalKey(key);
                }

                @Override
                public Octets marshalValue(V value)
                {
                    return OceanTable.this.marshalValue(value);
                }

                @Override
                public K unmarshalKey(Octets oc)
                {
                    return OceanTable.this.unmarshalKey(oc);
                }

                @Override
                public V unmarshalValue(Octets oc)
                {
                    return OceanTable.this.unmarshalValue(oc);
                }
            };
        }
        else if (Ocean.getInstance().getStorageEngine().equals("mongodb"))
        {
            innerTable = new MongodbTable<K, V>(id, name, lockName, localCacheSize)
            {
                @Override
                protected Class<V> getValueClass()
                {
                    return OceanTable.this.getValueClass();
                }

                @Override
                public Octets marshalKey(K key)
                {
                    return OceanTable.this.marshalKey(key);
                }

                @Override
                public Octets marshalValue(V value)
                {
                    return OceanTable.this.marshalValue(value);
                }

                @Override
                public K unmarshalKey(Octets oc)
                {
                    return OceanTable.this.unmarshalKey(oc);
                }

                @Override
                public V unmarshalValue(Octets oc)
                {
                    return OceanTable.this.unmarshalValue(oc);
                }

                @Override
                protected V regulateValue(V value)
                {
                    if (value instanceof Bean)
                    {
                        return (V)((Bean)value).copy();
                    }
                    return value;
                }
            };
        }
        else if (Ocean.getInstance().getStorageEngine().equals("file"))
        {
            innerTable = new FileTable<K, V>(id, name, lockName, localCacheSize)
            {
                @Override
                public Octets marshalKey(K key)
                {
                    return OceanTable.this.marshalKey(key);
                }

                @Override
                public Octets marshalValue(V value)
                {
                    return OceanTable.this.marshalValue(value);
                }

                @Override
                public K unmarshalKey(Octets oc)
                {
                    return OceanTable.this.unmarshalKey(oc);
                }

                @Override
                public V unmarshalValue(Octets oc)
                {
                    return OceanTable.this.unmarshalValue(oc);
                }
            };
        }
    }

    protected abstract Class<V> getValueClass();

    public Table<K, V> getTable()
    {
        return innerTable;
    }

    @Override
    public V get(K key)
    {
        return innerTable.get(key);
    }

    @Override
    public V getNoLock(K key)
    {
        return innerTable.getNoLock(key);
    }

    @Override
    public void set(K key, V value)
    {
        innerTable.set(key, value);
    }

    @Override
    public void put(K key, V value)
    {
        innerTable.put(key, value);
    }

    @Override
    public boolean add(K key, V value)
    {
        return innerTable.add(key, value);
    }

    @Override
    public boolean replace(K key, V value)
    {
        return innerTable.replace(key, value);
    }

    @Override
    public void remove(K key)
    {
        innerTable.remove(key);
    }

    @Override
    public void del(K key)
    {
        innerTable.del(key);
    }

    @Override
    public void lock(Collection<K> keys)
    {
        innerTable.lock(keys);
    }

    @Override
    public void flush() throws Exception
    {
        innerTable.flush();
    }

    @Override
    public K insert(V value)
    {
        return innerTable.insert(value);
    }
}
