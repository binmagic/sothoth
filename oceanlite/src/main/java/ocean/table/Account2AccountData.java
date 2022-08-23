/** 此代码由工具自动生成，请勿手动修改 */

package ocean.table;

import ocean.tablemodel.Table;

public final class Account2AccountData
{
    private static Table<String, ocean.bean.AccountData> INS;

    private Account2AccountData()
    {
    }

    public static ocean.bean.AccountData get(String key)
    {
        return INS.get(key);
    }

    public static ocean.bean.AccountData getNoLock(String key)
    {
        return INS.getNoLock(key);
    }

    public static void set(String key, ocean.bean.AccountData value)
    {
        INS.set(key, value);
    }

    public static void put(String key, ocean.bean.AccountData value)
    {
        INS.put(key, value);
    }

    public static boolean add(String key, ocean.bean.AccountData value)
    {
        return INS.add(key, value);
    }

    public static boolean replace(String key, ocean.bean.AccountData value)
    {
        return INS.replace(key, value);
    }

    public static void remove(String key)
    {
        INS.remove(key);
    }

    public static void del(String key)
    {
        INS.del(key);
    }

    public static void lock(java.util.Collection<String> keys)
    {
        INS.lock(keys);
    }

    public static Table<String, ocean.bean.AccountData> getTable()
    {
        return INS;
    }

    static void newInstance()
    {
        if (INS != null)
        {
            throw new RuntimeException("one table must only have one instance");
        }
        INS = new InnerAccount2AccountData();
    }

    private static final class InnerAccount2AccountData extends ocean.tablemodel.FileTable<String, ocean.bean.AccountData>
    {
        private InnerAccount2AccountData()
        {
            super(1028, "account2accountdata", "accountlock", 10000);
        }

        @Override
        protected common.Octets marshalKey(String key)
        {
            return new common.Octets().push(key);
        }

        @Override
        protected common.Octets marshalValue(ocean.bean.AccountData value)
        {
            return new common.Octets().push(value);
        }

        @Override
        protected String unmarshalKey(common.Octets oc)
        {
            String key = "";
            key = oc.popString();
            return key;
        }

        @Override
        protected ocean.bean.AccountData unmarshalValue(common.Octets oc)
        {
            ocean.bean.AccountData value = new ocean.bean.AccountData();
            oc.pop(value);
            return value;
        }
    }
}
