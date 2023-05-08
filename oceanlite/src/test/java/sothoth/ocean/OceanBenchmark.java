package sothoth.ocean;

import org.junit.Test;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.table.AccountMongodbTable;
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
}
