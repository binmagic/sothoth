package sothoth.test.junit;

import sothoth.ocean.base.Conf;
import sothoth.ocean.Ocean;
import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.table.Account2AccountData;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import sothoth.test.procedure.AddAccountProcedure;
import sothoth.test.procedure.DeleteAccountProcedure;
import sothoth.test.procedure.ResultEnum;
import sothoth.test.procedure.UpdateAccountProcedure;

/**
 * 测试基本的增删改查。这里的每个Procedure都非常简单，只执行一个单一操作
 */
public class BaseTest extends OceanTest
{
    private final String account = "Nicole";
    private final int roleId = 10001;

    @Before
    public void init()
    {
        // 考虑到测试数据可能已经存在，首先要删除数据，确保数据不存在
        Procedure delProcedure = new DeleteAccountProcedure(account, ResultEnum.TRUE);
        delProcedure.call();
    }

    @Test
    public void testConfig()
    {
        Conf config = Ocean.getInstance().getConf();
        Assert.assertEquals("ocean.meta.xml", config.getMetaFile());
    }

    /**
     * 验证查询失败，也就是不存在的数据确实查不到
     */
    @Test
    public void testNotExists()
    {
        AccountData accountData = Account2AccountData.getNoLock(account);
        Assert.assertNull(accountData);
    }

    /**
     * 验证添加数据失败，查询不到
     */
    @Test
    public void testAddFailure()
    {
        Procedure addProcedure = new AddAccountProcedure(account, roleId, ResultEnum.FALSE);
        addProcedure.call();
        AccountData accountData = Account2AccountData.getNoLock(account);
        Assert.assertNull(accountData);
    }

    /**
     * 验证添加数据成功，可以查询到，而且内容与预期一致
     */
    @Test
    public void testAddSuccess()
    {
        Procedure addProcedure = new AddAccountProcedure(account, roleId, ResultEnum.TRUE);
        addProcedure.call();
        AccountData accountData = Account2AccountData.getNoLock(account);
        Assert.assertNotNull(accountData);
        Assert.assertEquals(roleId, accountData.getRoleId());
    }

    /**
     * 验证数据修改，修改后与预期一致
     */
    @Test
    public void testUpdate()
    {
        Procedure addProcedure = new AddAccountProcedure(account, roleId, ResultEnum.TRUE);
        addProcedure.call();
        AccountData accountData = Account2AccountData.getNoLock(account);
        int roleId2 = 10002;
        Procedure updateProcedure = new UpdateAccountProcedure(account, accountData, roleId2, ResultEnum.TRUE);
        updateProcedure.call();
        Assert.assertEquals(roleId2, accountData.getRoleId());
    }
}
