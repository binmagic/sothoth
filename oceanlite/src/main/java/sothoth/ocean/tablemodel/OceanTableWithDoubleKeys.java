package sothoth.ocean.tablemodel;

import sothoth.ocean.db.mongodb.KeyValueWrapper;

import java.util.Map;

@SuppressWarnings("checkstyle:ClassTypeParameterName")
public abstract class OceanTableWithDoubleKeys<K1, K2, V> extends OceanTable<String, KeyValueWrapper<K1, K2, V>>
{

    protected OceanTableWithDoubleKeys(int id, String name, String lockName, int localCacheSize, boolean isMemory, boolean isDoubleKeysTable)
    {
        super(id, name, lockName, localCacheSize, isMemory, isDoubleKeysTable);
    }

    public Map<K2, V> traverseByFirstKey(K1 key1)
    {
        if (!(getTable() instanceof MongodbTable))
        {
            throw new RuntimeException("only mongodb engine insist double keys");
        }

        return ((MongodbTableWithDoubleKeys<K1, K2, V>)getTable()).traverseByFirstKey(key1);
        //        return Collections.emptyMap();
    }

}
