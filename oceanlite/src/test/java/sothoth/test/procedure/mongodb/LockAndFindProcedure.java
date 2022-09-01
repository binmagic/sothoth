package sothoth.test.procedure.mongodb;

import org.junit.Assert;
import sothoth.ocean.Procedure;
import sothoth.ocean.transaction.RecordKey;
import sothoth.ocean.transaction.Transaction;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.table.AccountMongodbTable;

/**
 * 验证Table.getNoLock()不获取锁，Table.get()获取锁
 */
public class LockAndFindProcedure extends Procedure
{
    private String account;

    public LockAndFindProcedure(String account)
    {
        this.account = account;
    }

    @Override
    protected boolean process() throws Exception
    {
        RecordKey recordKey = new RecordKey(AccountMongodbTable.getTable().getLockOrder(), account);
        AccountData accountData = AccountMongodbTable.getNoLock(account);
        Assert.assertFalse(Transaction.current().containsLock(recordKey));
        accountData = AccountMongodbTable.get(account);
        Assert.assertTrue(Transaction.current().containsLock(recordKey));
        return false;
    }
}
