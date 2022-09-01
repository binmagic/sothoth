package sothoth.test.procedure.mongodb;

import org.junit.Assert;
import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.procedure.ResultEnum;

public class CombineProcedure extends Procedure
{
    private String account;
    private int roleId;
    private ResultEnum resultType;

    public CombineProcedure(String account, int roleId, ResultEnum resultType)
    {
        this.account = account;
        this.roleId = roleId;
        this.resultType = resultType;
    }

    @Override
    protected boolean process()
    {
        int newRoleId = 20002;
        int newRoleId2 = 30002;

        // 添加新数据，并验证添加是否成功
        Procedure p1 = new AddAccountProcedure(account, roleId, ResultEnum.REAL);
        boolean result = p1.call();
        Assert.assertTrue(result);
        AccountData accountData = AccountMongodbTable.getNoLock(account);
        Assert.assertNotNull(accountData);

        // 修改数据，并验证修改是否成功
        Procedure p2 = new UpdateAccountProcedure(account, accountData, newRoleId, ResultEnum.REAL);
        result = p2.call();
        Assert.assertTrue(result);
        Assert.assertEquals(newRoleId, accountData.getRoleId());

        // 修改数据，但修改后返回false，表示修改失败，验证修改是否会回滚
        Procedure p3 = new UpdateAccountProcedure(account, accountData, newRoleId2, ResultEnum.FALSE);
        result = p3.call();
        Assert.assertFalse(result);
        Assert.assertNotEquals(newRoleId2, accountData.getRoleId());
        return resultType.getResult(result);
    }
}
