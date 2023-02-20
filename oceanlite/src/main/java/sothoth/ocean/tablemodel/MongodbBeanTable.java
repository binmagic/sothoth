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

    protected V regulateValue(V value)
    {
        // 执行copy是为了在Bean发生嵌套的时候，给内部的Bean的field字段赋值。field字段在以反射方式序列化的时候没有赋值
        // 比如BeanA里面有一个map，map的值是BeanB，调用copy是为了给BeanB的field字段赋值。
        return (V)value.copy();
    }

    protected V copy(V value)
    {
        return (V)value.copy();
    }
}
