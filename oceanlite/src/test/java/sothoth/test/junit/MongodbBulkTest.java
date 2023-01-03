package sothoth.test.junit;

import meta.common.logging.Logger;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import sothoth.ocean.Procedure;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.procedure.ResultEnum;
import sothoth.test.procedure.mongodb.AddAccountProcedure;
import sothoth.test.procedure.mongodb.DeleteAccountProcedure;
import sothoth.test.procedure.mongodb.UpdateAccountProcedure;

public class MongodbBulkTest extends OceanTest
{
    @Before
    public void init()
    {
        oceanInit("config.yaml");
    }

    @Test
    public void testBulk() throws InterruptedException
    {
        bulk();
    }

    private static void bulk() throws InterruptedException
    {
        String accountBase = "account";
        int roleId = 1;
        int loopNum = 500000;
        long sleepMs = 5000;

        for (int i = 0; i < loopNum; i++)
        {
            String account = accountBase + i;
            Procedure addProcedure = new AddAccountProcedure(account, i + roleId, ResultEnum.TRUE);
            addProcedure.call();
        }
        Thread.sleep(sleepMs);

        for (int i = 0; i < loopNum; i++)
        {
            String account = accountBase + i;
            int roleId2 = 20002 + i;
            AccountData accountData = AccountMongodbTable.getNoLock(account);
            Procedure updateProcedure = new UpdateAccountProcedure(account, accountData, roleId2, ResultEnum.TRUE);
            updateProcedure.call();
        }
        Thread.sleep(sleepMs);

        for (int i = 0; i < loopNum; i++)
        {
            String account = accountBase + i;
            Procedure delProcedure = new DeleteAccountProcedure(account, ResultEnum.TRUE);
            delProcedure.call();
        }
        Thread.sleep(sleepMs);
    }

    @After
    public void testOver()
    {
        shutdown();
    }

    public static void main(String[] args) throws InterruptedException
    {
        Logger.info("gzc start main()");
        oceanInit("config.yaml");
        bulk();
        shutdown();
        Logger.info("gzc end main()");
    }
}
