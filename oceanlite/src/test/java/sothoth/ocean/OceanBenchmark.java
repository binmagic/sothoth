package sothoth.ocean;

import meta.common.util.RandomUtils;
import org.junit.Test;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.bean.ComplexTestBean;
import sothoth.test.ocean.bean.ItemBean;
import sothoth.test.ocean.table.AccountMongodbTable;
import sothoth.test.ocean.table.ComplexMongodbTable;
import sothoth.test.ocean.table.ComplexMongodbTable1;
import sothoth.test.ocean.table.ComplexMongodbTable10;
import sothoth.test.ocean.table.ComplexMongodbTable11;
import sothoth.test.ocean.table.ComplexMongodbTable12;
import sothoth.test.ocean.table.ComplexMongodbTable13;
import sothoth.test.ocean.table.ComplexMongodbTable14;
import sothoth.test.ocean.table.ComplexMongodbTable15;
import sothoth.test.ocean.table.ComplexMongodbTable16;
import sothoth.test.ocean.table.ComplexMongodbTable17;
import sothoth.test.ocean.table.ComplexMongodbTable18;
import sothoth.test.ocean.table.ComplexMongodbTable19;
import sothoth.test.ocean.table.ComplexMongodbTable2;
import sothoth.test.ocean.table.ComplexMongodbTable20;
import sothoth.test.ocean.table.ComplexMongodbTable3;
import sothoth.test.ocean.table.ComplexMongodbTable4;
import sothoth.test.ocean.table.ComplexMongodbTable5;
import sothoth.test.ocean.table.ComplexMongodbTable6;
import sothoth.test.ocean.table.ComplexMongodbTable7;
import sothoth.test.ocean.table.ComplexMongodbTable8;
import sothoth.test.ocean.table.ComplexMongodbTable9;
import sothoth.test.ocean.table.IntIntTable;
import sothoth.test.ocean.table.LongLongTable;

import java.util.Random;
import java.util.concurrent.CountDownLatch;

import static sothoth.ocean.transaction.LockOrderException.COUNT;

public class OceanBenchmark extends AbstractOceanTest
{

    private int operateAccountTable(int sleep, boolean write) throws InterruptedException
    {
        final Random random = new Random();
        sleep = randomSleep(sleep, random);
        int num = random.nextInt(100);
        String key = String.valueOf(num);
        AccountData accountData = AccountMongodbTable.get(key);
        if (write)
        {
            if (accountData == null)
            {
                accountData = new AccountData();
                AccountMongodbTable.put(key, accountData);
            }
            accountData.setCreateTime(num + random.nextInt(100));
        }
        sleep = randomSleep(sleep, random);

        return sleep;
    }

    private int operateLongLongTable(int sleep, boolean write) throws InterruptedException
    {
        final Random random = new Random();
        sleep = randomSleep(sleep, random);
        long num = random.nextInt(100);
        if (write)
        {
            LongLongTable.put(num, num + random.nextInt(100));
        }
        sleep = randomSleep(sleep, random);

        return sleep;
    }

    private static int randomSleep(int sleep, Random random) throws InterruptedException
    {
        if (sleep > 0 && random.nextInt(10) == 0)
        {
            Thread.sleep(1000);
            sleep -= 1;
        }
        return sleep;
    }

    @Test
    public void testMultiReadWriteTransaction() throws Exception
    {
        int testCount = 100_000_000;
        CountDownLatch countDownLatch = new CountDownLatch(testCount);
        long timeMillis = System.currentTimeMillis();
        for (int i = 0; i < testCount; i++)
        {
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    int sleepTime = 0;
                    for (int i = 0; i < 1; i++)
                    {
                        sleepTime = operateAccountTable(sleepTime, true);
                    }
                    for (int i = 0; i < 1; i++)
                    {
                        sleepTime = operateLongLongTable(sleepTime, true);
                    }
                    //                    sleepTime = randomSleep(sleepTime, new Random());
                    countDownLatch.countDown();
                    return true;
                }
            }.submit();
        }
        countDownLatch.await();
        System.out.println("time: " + (System.currentTimeMillis() - timeMillis));
        System.out.println(COUNT);
    }

    @Test
    public void testMultiReadOnlyTransaction() throws Exception
    {
        int testCount = 1000_000_000;
        CountDownLatch countDownLatch = new CountDownLatch(testCount);
        long timeMillis = System.currentTimeMillis();
        for (int i = 0; i < testCount; i++)
        {
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    int sleepTime = 0;
                    for (int i = 0; i < 1; i++)
                    {
                        sleepTime = operateAccountTable(sleepTime, false);
                    }
                    for (int i = 0; i < 1; i++)
                    {
                        sleepTime = operateLongLongTable(sleepTime, false);
                    }
                    //                    sleepTime = randomSleep(sleepTime, new Random());
                    countDownLatch.countDown();
                    return true;
                }
            }.submit();
        }
        countDownLatch.await();
        System.out.println("time: " + (System.currentTimeMillis() - timeMillis));
        System.out.println(COUNT);
    }

    @Test
    public void testNoCache() throws Exception
    {
        int testCount = 100_000_000;
        CountDownLatch countDownLatch = new CountDownLatch(testCount);
        long timeMillis = System.currentTimeMillis();
        for (int i = 0; i < testCount; i++)
        {
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    LongLongTable.get(meta.common.util.Random.randomLong(Long.MAX_VALUE));
                    countDownLatch.countDown();
                    return true;
                }
            }.submit();
        }
        countDownLatch.await();
        System.out.println("time: " + (System.currentTimeMillis() - timeMillis));
        System.out.println(COUNT);
    }

    @Test
    public void testCache() throws Exception
    {
        int testCount = 100_000_000;
        CountDownLatch countDownLatch = new CountDownLatch(testCount);
        long timeMillis = System.currentTimeMillis();
        for (int i = 0; i < testCount; i++)
        {
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    LongLongTable.get(meta.common.util.Random.randomLong(10000));
                    countDownLatch.countDown();
                    return true;
                }
            }.submit();
        }
        countDownLatch.await();
        System.out.println("time: " + (System.currentTimeMillis() - timeMillis));
        System.out.println(COUNT);
    }

    @Test
    public void testSimpleWrite()
    {
        for (int i = 1_900_000; i < 128_911_000; i++)
        {
            final long j = i;
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    IntIntTable.put(RandomUtils.random(0, 10000), RandomUtils.random(0, 10000));
                    return true;
                }
            }.submit();
        }
    }

    @Test
    public void testComplexWrite()
    {
        for (int i = 1900_000; i < 8911_000; i++)
        {
            final long j = i;
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    long random = RandomUtils.random(0, 10000);
                    ComplexMongodbTable.put(random, getComplexBean((int)j));
                    ComplexMongodbTable1.put(random, getComplexBean((int)j));
                    ComplexMongodbTable2.put(random, getComplexBean((int)j));
                    ComplexMongodbTable3.put(random, getComplexBean((int)j));
                    ComplexMongodbTable4.put(random, getComplexBean((int)j));
                    ComplexMongodbTable5.put(random, getComplexBean((int)j));
                    ComplexMongodbTable6.put(random, getComplexBean((int)j));
                    ComplexMongodbTable7.put(random, getComplexBean((int)j));
                    ComplexMongodbTable8.put(random, getComplexBean((int)j));
                    ComplexMongodbTable9.put(random, getComplexBean((int)j));
                    ComplexMongodbTable10.put(random, getComplexBean((int)j));
                    ComplexMongodbTable11.put(random, getComplexBean((int)j));
                    ComplexMongodbTable12.put(random, getComplexBean((int)j));
                    ComplexMongodbTable13.put(random, getComplexBean((int)j));
                    ComplexMongodbTable14.put(random, getComplexBean((int)j));
                    ComplexMongodbTable15.put(random, getComplexBean((int)j));
                    ComplexMongodbTable16.put(random, getComplexBean((int)j));
                    ComplexMongodbTable17.put(random, getComplexBean((int)j));
                    ComplexMongodbTable18.put(random, getComplexBean((int)j));
                    ComplexMongodbTable19.put(random, getComplexBean((int)j));
                    ComplexMongodbTable20.put(random, getComplexBean((int)j));
                    return true;
                }
            }.submit();
        }
    }

    @Test
    public void testComplexWriteWithDiffLocks()
    {
        for (int i = 1900_000; i < 8911_000; i++)
        {
            final long j = i;
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    long random = RandomUtils.random(0, 10000);
                    ComplexMongodbTable.put(random + 1, getComplexBean((int)j));
                    ComplexMongodbTable1.put(random + 2, getComplexBean((int)j));
                    ComplexMongodbTable2.put(random + 3, getComplexBean((int)j));
                    ComplexMongodbTable3.put(random + 4, getComplexBean((int)j));
                    ComplexMongodbTable4.put(random + 5, getComplexBean((int)j));
                    ComplexMongodbTable5.put(random + 6, getComplexBean((int)j));
                    ComplexMongodbTable6.put(random + 7, getComplexBean((int)j));
                    ComplexMongodbTable7.put(random + 8, getComplexBean((int)j));
                    ComplexMongodbTable8.put(random + 9, getComplexBean((int)j));
                    ComplexMongodbTable9.put(random + 10, getComplexBean((int)j));
                    ComplexMongodbTable10.put(random + 11, getComplexBean((int)j));
                    ComplexMongodbTable11.put(random + 12, getComplexBean((int)j));
                    ComplexMongodbTable12.put(random + 13, getComplexBean((int)j));
                    ComplexMongodbTable13.put(random + 14, getComplexBean((int)j));
                    ComplexMongodbTable14.put(random + 15, getComplexBean((int)j));
                    ComplexMongodbTable15.put(random + 16, getComplexBean((int)j));
                    ComplexMongodbTable16.put(random + 17, getComplexBean((int)j));
                    ComplexMongodbTable17.put(random + 18, getComplexBean((int)j));
                    ComplexMongodbTable18.put(random + 19, getComplexBean((int)j));
                    ComplexMongodbTable19.put(random + 20, getComplexBean((int)j));
                    ComplexMongodbTable20.put(random + 21, getComplexBean((int)j));
                    return true;
                }
            }.submit();
        }
    }

    private static ComplexTestBean getComplexBean(int j)
    {
        ItemBean itemBean2 = new ItemBean();
        itemBean2.setConfigId(2);
        ItemBean itemBean3 = new ItemBean();
        itemBean3.setConfigId(3);
        ItemBean itemBean4 = new ItemBean();
        itemBean4.setConfigId(4);

        ComplexTestBean bean = new ComplexTestBean();
        bean.setIntNumber(j);
        bean.setFloatNumber(j);
        bean.setLongNumber(j);
        bean.setStrValue(String.valueOf(j));

        bean.getIntList().add(j);
        bean.getStringList().add(String.valueOf(j));
        bean.getIntMap().put(j, (long)j);
        bean.getLongMap().put((long)j, String.valueOf(j));
        bean.getStrMap().put(String.valueOf(j), j);
        bean.getLongSet().add((long)j);
        bean.getStrSet().add(String.valueOf(j));

        bean.getMainBean().setConfigId(1);
        bean.getMainBean().getProperties().add(String.valueOf(j));
        bean.getBeanList().add(itemBean2);
        bean.getBeanSet().add(itemBean3);
        bean.getBeanMap().put(4, itemBean4);
        return bean;
    }
}
