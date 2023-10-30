package sothoth.ocean.tablemodel;

import java.util.Map;

@SuppressWarnings("checkstyle:ClassTypeParameterName")
public abstract class MongodbTableWithDoubleKeys<K1, K2, V> extends MongodbTable<String, V>
{
    protected MongodbTableWithDoubleKeys(int id, String name, String lockName, int localCacheSize)
    {
        super(id, name, lockName, localCacheSize);
        createIndex(getFirstKeyName());
    }

    public static String getFirstKeyName()
    {
        return "firstKey__";
    }

    public static String getSecondKeyName()
    {
        return "secondKey__";
    }

    public Map<K2, V> traverseByFirstKey(K1 k1)
    {
        return oceanDb.traverseByFirstKey(name, getFirstKeyName(), k1, getValueClass());
    }
}
