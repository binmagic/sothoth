package sothoth.ocean.tablemodel;

import sothoth.ocean.base.Bean;

public abstract class MongodbBeanTable<K, V extends Bean> extends MongodbTable<K, V>
{
    protected MongodbBeanTable(int id, String name, String lockName)
    {
        super(id, name, lockName);
    }

    protected MongodbBeanTable(int id, String name, String lockName, int localCacheSize)
    {
        super(id, name, lockName, localCacheSize);
    }

    protected MongodbBeanTable(int id, String name, String lockName, int localCacheSize, int expireMinutes)
    {
        super(id, name, lockName, localCacheSize, expireMinutes);
    }

    protected V copyBeanValue(V value)
    {
        return (V)value.copy();
    }
}
