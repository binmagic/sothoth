package sothoth.test.junit;

import org.junit.Assert;
import org.junit.Test;
import sothoth.ocean.Ocean;
import sothoth.test.ocean.table.GlobalNextID;
import sothoth.test.ocean.table.Role2Account;
import sothoth.test.procedure.mongodb.Role2AccountProcedure;
import sothoth.test.procedure.mongodb.GlobalNextIDProcedure;

/**
 * 测试Table的内容不是Bean的表
 */
public class ValueTableTest extends OceanTest
{
    /**
     * 测试Table的内容是String的情况，先添加记录，然后查看记录是否存在
     */
    @Test
    public void testStringTableAdd() throws InterruptedException
    {
        if (new Role2AccountProcedure(402L, "midamia").call())
        {
            Ocean.getInstance().startFlush();
            Thread.sleep(1000);
        }
        Assert.assertEquals("midamia", Role2Account.getNoLock(402L));
    }

    /**
     * 测试Table的内容是整数的情况，先添加记录，然后查看记录是否存在
     */
    @Test
    public void testIntegerTableAdd() throws InterruptedException
    {
        if (new GlobalNextIDProcedure(402, 200).call())
        {
            Ocean.getInstance().startFlush();
            Thread.sleep(1000);
        }
        Assert.assertEquals(200, GlobalNextID.getNoLock(402).intValue());
    }
}
