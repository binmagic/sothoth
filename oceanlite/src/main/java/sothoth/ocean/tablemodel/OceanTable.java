package sothoth.ocean.tablemodel;

import sothoth.ocean.Ocean;

import java.util.Collection;

public abstract class OceanTable<K, V> implements Storage<K, V>
{
    private Table<K, V> innerTable;

    protected OceanTable(int id, String name, String lockName, int localCacheSize, boolean isMemory, boolean isDoubleKeysTable)
    {
        if (isMemory)
        {
            innerTable = TableFactory.createMemoryTable(id, name, lockName, this);
            return;
        }
        innerTable = Ocean.getInstance().getOceanDb().createTable(id, name, lockName, localCacheSize, this, isDoubleKeysTable);
    }

    protected OceanTable(int id, String name, String lockName, int localCacheSize, boolean isMemory)
    {
        this(id, name, lockName, localCacheSize, isMemory, false);
    }

    public abstract Class<V> getValueClass();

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
    public int flush() throws Exception
    {
        return innerTable.flush();
    }

    @Override
    public K insert(V value)
    {
        return innerTable.insert(value);
    }
}
