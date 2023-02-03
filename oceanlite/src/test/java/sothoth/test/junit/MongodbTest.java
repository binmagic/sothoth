package sothoth.test.junit;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import sothoth.ocean.Ocean;
import sothoth.ocean.Procedure;
import sothoth.ocean.tablemodel.MongodbTable;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.bean.CellBox;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.ocean.table.CellMongodbTable;
import sothoth.test.procedure.ResultEnum;
import sothoth.test.procedure.mongodb.AddAccountProcedure;
import sothoth.test.procedure.mongodb.AddCellProcedure;
import sothoth.test.procedure.mongodb.DeleteAccountProcedure;
import sothoth.test.procedure.mongodb.UpdateAccountProcedure;

import java.io.IOException;

/**
 * 使用Mongodb落盘存储的相关测试
 * <br>
 * 测试基本的增删改查。这里的每个Procedure都非常简单，只执行一个单一操作
 */
public class MongodbTest extends OceanTest
{
    private static final String account = "Nicole";
    private static final int roleId = 10001;

    @Before
    public void init()
    {
        Assert.assertTrue(AccountMongodbTable.getTable() instanceof MongodbTable);
        // 考虑到测试数据可能已经存在，首先要删除数据，确保数据不存在
        Procedure delProcedure = new DeleteAccountProcedure(account, ResultEnum.TRUE);
        delProcedure.call();
    }

    /**
     * 验证查询失败，也就是不存在的数据确实查不到
     */
    @Test
    public void testNotExists()
    {
        AccountData accountData = AccountMongodbTable.getNoLock(account);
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
        AccountData accountData = AccountMongodbTable.getNoLock(account);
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
        Ocean.getInstance().flush();
        AccountData accountData = AccountMongodbTable.getNoLock(account);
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
        AccountData accountData = AccountMongodbTable.getNoLock(account);
        int roleId2 = 10002;
        Procedure updateProcedure = new UpdateAccountProcedure(account, accountData, roleId2, ResultEnum.TRUE);
        updateProcedure.call();

        Assert.assertEquals(roleId2, accountData.getRoleId());
        Assert.assertEquals(4, accountData.getFriendList().size());
        Assert.assertTrue(accountData.getFriendList().contains("20004"));
        Assert.assertEquals(4, accountData.getTestBeanMap().size());
    }

    /**
     * 借助CellMongodbTable，测试整数作为map的key的情况
     */
    @Test
    public void testIntMapKey()
    {
        CellBox cellBox = CellMongodbTable.getNoLock(5001L);
        if (cellBox == null)
        {
            Procedure procedure = new AddCellProcedure(5001L);
            boolean b = procedure.call();
            Assert.assertTrue(b);
        }
    }

    public static void main(String[] args) throws IOException
    {
        oceanInit(args[0]);
        int num = Integer.parseInt(args[1]);
        Procedure del = new DeleteAccountProcedure(account, ResultEnum.TRUE);
        del.call();
        for (int i = 0; i < num; i++)
        {
            Procedure addProcedure = new AddAccountProcedure(account, roleId, ResultEnum.TRUE);
            addProcedure.call();

            int roleId2 = 10002;
            AccountData accountData = AccountMongodbTable.getNoLock(account);
            Procedure updateProcedure = new UpdateAccountProcedure(account, accountData, roleId2, ResultEnum.TRUE);
            updateProcedure.call();

            Procedure delProcedure = new DeleteAccountProcedure(account, ResultEnum.TRUE);
            delProcedure.call();
        }
        shutdown();
    }
}
