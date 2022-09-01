package sothoth.test.junit;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.procedure.ResultEnum;
import sothoth.test.procedure.mongodb.CombineProcedure;
import sothoth.test.procedure.mongodb.DeleteAccountProcedure;

/**
 * 这里对复杂的Procedure进行验证，利用CombineProcedure，里面包含对其他Procedure的嵌套调用
 * <br>
 * 本测试采用MongodbTable
 */
public class TransactionTest extends OceanTest
{
    private final String account = "Tina";
    private final int roleId = 10002;

    @Before
    public void init()
    {
        // 考虑到测试数据可能已经存在，首先要删除数据，确保数据不存在
        Procedure delProcedure = new DeleteAccountProcedure(account, ResultEnum.TRUE);
        delProcedure.call();
        AccountData accountData = AccountMongodbTable.getNoLock(account);
        Assert.assertNull(accountData);
    }

    /**
     * 一次调用一组Procedure，最后返回false，验证是否全部回滚，最后新数据应该不存在
     */
    @Test
    public void testTransactionRollback()
    {
        Procedure procedure = new CombineProcedure(account, roleId, ResultEnum.FALSE);
        procedure.call();
        AccountData accountData = AccountMongodbTable.getNoLock(account);
        Assert.assertNull(accountData);
    }

    /**
     * 一次调用一组Procedure，最后返回true（内部包含有调用失败的子Procedure）
     * <br>
     * 验证是否失败的子Procedure回滚，而成功的子Procedure被提交
     */
    @Test
    public void testTransactionCommit()
    {
        Procedure procedure = new CombineProcedure(account, roleId, ResultEnum.TRUE);
        procedure.call();
        AccountData accountData = AccountMongodbTable.getNoLock(account);
        Assert.assertNotNull(accountData);
        Assert.assertEquals(20002, accountData.getRoleId());
    }
}
