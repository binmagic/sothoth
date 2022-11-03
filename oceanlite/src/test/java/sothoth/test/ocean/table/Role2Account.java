package sothoth.test.ocean.table;


import meta.common.io.Octets;
import sothoth.ocean.tablemodel.Table;

public final class Role2Account
{
    private static Table<Long, String> INS;

    private Role2Account()
    {
    }

    public static String get(Long key)
    {
        return INS.get(key);
    }

    public static String getNoLock(Long key)
    {
        return INS.getNoLock(key);
    }

    public static void set(Long key, String value)
    {
        INS.set(key, value);
    }

    public static void put(Long key, String value)
    {
        INS.put(key, value);
    }

    public static boolean add(Long key, String value)
    {
        return INS.add(key, value);
    }

    public static boolean replace(Long key, String value)
    {
        return INS.replace(key, value);
    }

    public static void remove(Long key)
    {
        INS.remove(key);
    }

    public static void del(Long key)
    {
        INS.del(key);
    }

    public static void lock(java.util.Collection<Long> keys)
    {
        INS.lock(keys);
    }

    public static Table<Long, String> getTable()
    {
        return INS;
    }

    static void newInstance()
    {
        if (INS != null)
        {
            throw new RuntimeException("one table must only have one instance");
        }
        INS = new InnerRole2Account();
    }

    private static final class InnerRole2Account extends sothoth.ocean.tablemodel.MongodbTable<Long, String>
    {
        private InnerRole2Account()
        {
            super(1030, "role2account", "rolelock");
        }

        @Override
        protected Octets marshalKey(Long key)
        {
            return new Octets().push(key);
        }

        @Override
        protected Octets marshalValue(String value)
        {
            return new Octets().push(value);
        }

        @Override
        protected Long unmarshalKey(Octets oc)
        {
            long key;
            key = oc.popLong();
            return key;
        }

        @Override
        protected String unmarshalValue(Octets oc)
        {
            String value = "";
            value = oc.popString();
            return value;
        }
        @Override
        public Class<String> getValueClass()
        {
            return String.class;
        }
    }
}
