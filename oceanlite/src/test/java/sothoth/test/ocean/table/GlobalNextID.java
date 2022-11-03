package sothoth.test.ocean.table;

import meta.common.io.Octets;
import sothoth.ocean.tablemodel.Table;

public final class GlobalNextID
{
    private static Table<Integer, Integer> INS;

    private GlobalNextID()
    {
    }

    public static Integer get(Integer key)
    {
        return INS.get(key);
    }

    public static Integer getNoLock(Integer key)
    {
        return INS.getNoLock(key);
    }

    public static void set(Integer key, Integer value)
    {
        INS.set(key, value);
    }

    public static void put(Integer key, Integer value)
    {
        INS.put(key, value);
    }

    public static boolean add(Integer key, Integer value)
    {
        return INS.add(key, value);
    }

    public static boolean replace(Integer key, Integer value)
    {
        return INS.replace(key, value);
    }

    public static void remove(Integer key)
    {
        INS.remove(key);
    }

    public static void del(Integer key)
    {
        INS.del(key);
    }

    public static void lock(java.util.Collection<Integer> keys)
    {
        INS.lock(keys);
    }

    public static Table<Integer, Integer> getTable()
    {
        return INS;
    }

    static void newInstance()
    {
        if (INS != null)
        {
            throw new RuntimeException("one table must only have one instance");
        }
        INS = new InnerGlobalNextid();
    }

    private static final class InnerGlobalNextid extends sothoth.ocean.tablemodel.MongodbTable<Integer, Integer>
    {
        private InnerGlobalNextid()
        {
            super(1029, "globalnextid", "globalnextidlock");
        }

        @Override
        protected Octets marshalKey(Integer key)
        {
            return new Octets().push(key);
        }

        @Override
        protected Octets marshalValue(Integer value)
        {
            return new Octets().push(value);
        }

        @Override
        protected Integer unmarshalKey(Octets oc)
        {
            int key;
            key = oc.popInt();
            return key;
        }

        @Override
        protected Integer unmarshalValue(Octets oc)
        {
            int value;
            value = oc.popInt();
            return value;
        }

        @Override
        public Class<Integer> getValueClass()
        {
            return Integer.class;
        }
    }
}
