package sothoth.test.junit;

import org.junit.Before;
import org.junit.Test;
import sothoth.ocean.Ocean;
import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.procedure.ResultEnum;
import sothoth.test.procedure.mongodb.AddAccountProcedure;
import sothoth.test.procedure.mongodb.DeleteAccountProcedure;
import sothoth.test.procedure.mongodb.UpdateAccountProcedure;

/**
 * 分批次进行批处理测试
 *
 * @author guozhicheng
 * @time 2023/3/30 17:18
 */
public class MongodbBatchBulkTest extends OceanTest
{
    private Ocean ocean;
    
    @Before
    public void init()
    {
        this.ocean = Ocean.getInstance();
    }
    
    @Test
    public void testBatchBulk() throws InterruptedException
    {
        String accountBase = "account";
        int roleId = 1;
        int loopNum = 2000;
        long sleepMs = 7000;

        for (int i = 0; i < loopNum; i++)
        {
            String account = accountBase + i;
            Procedure addProcedure = new AddAccountProcedure(account, i + roleId, ResultEnum.TRUE);
            addProcedure.call();
        }
        this.ocean.flushInExecutor();

        for (int i = 0; i < loopNum; i++)
        {
            String account = accountBase + i;
            int roleId2 = 20002 + i;
            AccountData accountData = AccountMongodbTable.getNoLock(account);
            Procedure updateProcedure = new UpdateAccountProcedure(account, accountData, roleId2, ResultEnum.TRUE);
            updateProcedure.call();
        }
        this.ocean.flushInExecutor();

        for (int i = 0; i < loopNum; i++)
        {
            String account = accountBase + i;
            Procedure delProcedure = new DeleteAccountProcedure(account, ResultEnum.TRUE);
            delProcedure.call();
        }
        this.ocean.flushInExecutor();
    }

}
