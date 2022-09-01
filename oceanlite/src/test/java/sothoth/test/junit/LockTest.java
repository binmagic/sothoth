package sothoth.test.junit;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.procedure.ResultEnum;
import sothoth.test.procedure.mongodb.AddAccountProcedure;
import sothoth.test.procedure.mongodb.LockAndFindProcedure;

public class LockTest extends OceanTest
{
    private final String account = "Tina";
    private final int roleId = 10001;

    @Before
    public void init()
    {
        // 确保测试数据存在
        Procedure addProcedure = new AddAccountProcedure(account, roleId, ResultEnum.REAL);
        addProcedure.call();
        AccountData accountData = AccountMongodbTable.getNoLock(account);
        Assert.assertNotNull(accountData);
    }

    @Test
    public void testLockAndFind()
    {
        Procedure procedure = new LockAndFindProcedure(account);
        procedure.call();
    }
}
