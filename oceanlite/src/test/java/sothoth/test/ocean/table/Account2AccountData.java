/**
 * 此代码由工具自动生成，请勿手动修改
 */

package sothoth.test.ocean.table;

import meta.common.io.Octets;
import sothoth.ocean.tablemodel.MongoDBTable;
import sothoth.ocean.tablemodel.Table;
import sothoth.test.ocean.bean.AccountData;

public final class Account2AccountData
{
    private static Table<String, AccountData> INS;

    private Account2AccountData()
    {
    }

    public static AccountData get(String key)
    {
        return INS.get(key);
    }

    public static AccountData getNoLock(String key)
    {
        return INS.getNoLock(key);
    }

    public static void set(String key, AccountData value)
    {
        INS.set(key, value);
    }

    public static void put(String key, AccountData value)
    {
        INS.put(key, value);
    }

    public static boolean add(String key, AccountData value)
    {
        value.set_id(key);
        return INS.add(key, value);
    }

    public static boolean replace(String key, AccountData value)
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

    public static Table<String, AccountData> getTable()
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

    private static final class InnerAccount2AccountData extends MongoDBTable<String, AccountData>
    {
        private InnerAccount2AccountData()
        {
            super(1028, "account2accountdata", "accountlock", 10000);
        }

        @Override
        protected Octets marshalKey(String key)
        {
            return new Octets().push(key);
        }

        @Override
        protected Octets marshalValue(AccountData value)
        {
            return new Octets().push(value);
        }

        @Override
        protected String unmarshalKey(Octets oc)
        {
            String key = "";
            key = oc.popString();
            return key;
        }

        @Override
        protected AccountData unmarshalValue(Octets oc)
        {
            AccountData value = new AccountData();
            oc.pop(value);
            return value;
        }

        @Override
        protected Class<AccountData> getValueClass()
        {
            return AccountData.class;
        }
    }
}
