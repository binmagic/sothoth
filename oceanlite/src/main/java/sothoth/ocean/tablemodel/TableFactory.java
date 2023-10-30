package sothoth.ocean.tablemodel;

import meta.common.io.Octets;
import sothoth.ocean.base.Bean;

public class TableFactory
{
    public static <K, V> Table<K, V> createMemoryTable(int id, String name, String lockName, OceanTable<K, V> oceanTable)
    {
        return new MemoryTable<K, V>(id, name, lockName)
        {
            @Override
            public Octets marshalKey(K key)
            {
                return oceanTable.marshalKey(key);
            }

            @Override
            public Octets marshalValue(V value)
            {
                return oceanTable.marshalValue(value);
            }

            @Override
            public K unmarshalKey(Octets oc)
            {
                return oceanTable.unmarshalKey(oc);
            }

            @Override
            public V unmarshalValue(Octets oc)
            {
                return oceanTable.unmarshalValue(oc);
            }
        };
    }

    @SuppressWarnings("unchecked")
    public static <K, V> Table<K, V> createMongodbTable(int id, String name, String lockName, int localCacheSize, OceanTable<K, V> oceanTable,
            boolean isDoubleKeysTable)
    {
        if (isDoubleKeysTable)
        {
            return (Table<K, V>)new MongodbTableWithDoubleKeys<Object, Object, V>(id, name, lockName, localCacheSize)
            {

                @Override
                public Octets marshalKey(String key)
                {
                    return oceanTable.marshalKey((K)key);
                }

                @Override
                public Octets marshalValue(V value)
                {
                    return oceanTable.marshalValue(value);
                }

                @Override
                public String unmarshalKey(Octets oc)
                {
                    return (String)oceanTable.unmarshalKey(oc);
                }

                @Override
                public V unmarshalValue(Octets oc)
                {
                    return oceanTable.unmarshalValue(oc);
                }

                @Override
                protected Class<V> getValueClass()
                {
                    return oceanTable.getValueClass();
                }
            };
        }
        return new MongodbTable<K, V>(id, name, lockName, localCacheSize)
        {
            @Override
            protected Class<V> getValueClass()
            {
                return oceanTable.getValueClass();
            }

            @Override
            public Octets marshalKey(K key)
            {
                return oceanTable.marshalKey(key);
            }

            @Override
            public Octets marshalValue(V value)
            {
                return oceanTable.marshalValue(value);
            }

            @Override
            public K unmarshalKey(Octets oc)
            {
                return oceanTable.unmarshalKey(oc);
            }

            @Override
            public V unmarshalValue(Octets oc)
            {
                return oceanTable.unmarshalValue(oc);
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

    public static <K, V> Table<K, V> createFileTable(int id, String name, String lockName, int localCacheSize, OceanTable<K, V> oceanTable)
    {
        return new FileTable<K, V>(id, name, lockName, localCacheSize)
        {
            @Override
            public Octets marshalKey(K key)
            {
                return oceanTable.marshalKey(key);
            }

            @Override
            public Octets marshalValue(V value)
            {
                return oceanTable.marshalValue(value);
            }

            @Override
            public K unmarshalKey(Octets oc)
            {
                return oceanTable.unmarshalKey(oc);
            }

            @Override
            public V unmarshalValue(Octets oc)
            {
                return oceanTable.unmarshalValue(oc);
            }
        };
    }

}
