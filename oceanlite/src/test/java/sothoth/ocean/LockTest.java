package sothoth.ocean;

import org.junit.Assert;
import org.junit.Test;
import org.yaml.snakeyaml.Yaml;
import sothoth.ocean.base.Conf;
import sothoth.ocean.transaction.LockOrderChecker;
import sothoth.ocean.transaction.LockOrderException;
import sothoth.ocean.transaction.LockStatus;
import sothoth.ocean.transaction.RecordKey;
import sothoth.ocean.transaction.RecordLocks;
import sothoth.test.ocean.table.AccountFileTable;
import sothoth.test.ocean.table.CellMongodbTable;
import sothoth.test.ocean.table.IntIntTable;
import sothoth.test.ocean.table.TestMemoryTable;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class LockTest extends AbstractOceanTest
{
    private final long recordId = 1L;
    private final RecordKey recordKey = new RecordKey(TestMemoryTable.getTable().getLockOrder(), recordId);

    @Test
    public void testLockAndUnlock()
    {
        RecordLocks recordLocks = new RecordLocks();
        recordLocks.lockAndCheck(recordKey, 1);
        Assert.assertEquals(LockStatus.LOCK, recordLocks.getLockStatus(recordKey, 1));
        recordLocks.unlock(recordKey, 1);
        Assert.assertEquals(LockStatus.UNLOCK, recordLocks.getLockStatus(recordKey, 1));
    }

    /**
     * 验证加锁顺序，arg参数递增，检查结果为true，反之为false
     */
    @Test
    public void testLockAndCheck()
    {
        RecordLocks recordLocks = new RecordLocks();
        final boolean check3 = recordLocks.lockAndCheck(recordKey, 3);
        final boolean check4 = recordLocks.lockAndCheck(recordKey, 4);
        final boolean check2 = recordLocks.lockAndCheck(recordKey, 2);
        recordLocks.unlock(recordKey, 2);
        recordLocks.unlock(recordKey, 4);
        recordLocks.unlock(recordKey, 3);

        Assert.assertTrue(check3);
        Assert.assertTrue(check4);
        Assert.assertFalse(check2);
    }

    @Test
    public void testCheckAndLock()
    {
        Exception ex = null;
        RecordLocks recordLocks = new RecordLocks();
        recordLocks.checkAndLock(recordKey, 3);
        try
        {
            recordLocks.checkAndLock(recordKey, 4);
        }
        catch (Exception e)
        {
            ex = e;
        }
        recordLocks.unlock(recordKey, 3);

        Assert.assertNotNull(ex);
        Assert.assertEquals("LockOrderException", ex.getClass().getSimpleName());
    }

    /**
     * 验证不持有锁的查询
     */
    @Test
    public void testGetNoLock()
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                TestMemoryTable.getNoLock(recordId);
                Assert.assertEquals(LockStatus.UNLOCK, RecordLocks.getInstance().getLockStatus(recordKey, id));
                return true;
            }
        }.call();
    }

    /**
     * 验证持有锁的查询。事务完成后释放锁
     */
    @Test
    public void testGetWithLock()
    {
        Procedure procedure = new Procedure()
        {
            @Override
            protected boolean process()
            {
                TestMemoryTable.get(recordId);
                Assert.assertEquals(LockStatus.LOCK, RecordLocks.getInstance().getLockStatus(recordKey, id));
                return true;
            }
        };
        procedure.call();
        Assert.assertEquals(LockStatus.UNLOCK, RecordLocks.getInstance().getLockStatus(recordKey, procedure.getId()));
    }

    /**
     * 在多线程环境下执行Procedure，当出现并发获取表数据时，即使表不相同，只要锁的名字相同，记录的编号也相同，就是在获取同一把锁，其中一个Procedure就需要等待
     */
    @Test
    public void testConcurrentOperation() throws InterruptedException
    {
        Assert.assertEquals(TestMemoryTable.getTable().getLockName(), CellMongodbTable.getTable().getLockName());
        class Data
        {
            long costTime1;
            long costTime2;
        }

        final Data data = new Data();
        Ocean.getInstance().getSerializedExecutor().addQueueTask(new Object(), new Procedure()
        {
            @Override
            protected boolean process() throws InterruptedException
            {
                long startTime = System.currentTimeMillis();
                TestMemoryTable.get(recordId);
                data.costTime1 = System.currentTimeMillis() - startTime;
                Thread.sleep(150);
                return true;
            }
        });
        Ocean.getInstance().getSerializedExecutor().addQueueTask(new Object(), new Procedure()
        {
            @Override
            protected boolean process() throws InterruptedException
            {
                Thread.sleep(3);
                long startTime = System.currentTimeMillis();
                CellMongodbTable.get(recordId);
                data.costTime2 = System.currentTimeMillis() - startTime;
                return true;
            }
        });

        Thread.sleep(200);
        Assert.assertTrue(data.costTime1 < 10);
        Assert.assertTrue(data.costTime2 > 110);
    }

    /**
     * 1.测试 {@link sothoth.ocean.transaction.RecordLocks#ASCENDING}对锁异常影响 2.测试 {@link Procedure#id}生成时机对锁异常影响
     */
    @Test
    public void testLockException() throws InterruptedException
    {
        final AtomicInteger addTotal = new AtomicInteger(0);
        final AtomicInteger subTotal = new AtomicInteger(0);
        final int leftRange = 0;
        final int rightRange = 10;
        final AtomicInteger oldTotal = new AtomicInteger(0);
        final AtomicInteger newTotal = new AtomicInteger(0);
        int threads = 1_00_000;
        int sleepBefore = 1;
        int sleepAfter = 2;

        final CountDownLatch countDownLatch = new CountDownLatch(threads);
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                for (int i = leftRange; i < rightRange - leftRange; i++)
                {
                    Integer old = IntIntTable.get(i);
                    if (old != null)
                    {
                        oldTotal.addAndGet(old);
                    }
                }
                return true;
            }
        }.call();

        for (int i = 0; i < threads; i++)
        {
            new Procedure()
            {
                @Override
                protected boolean process() throws Exception
                {
                    Random random = new Random();
                    Thread.sleep(random.nextInt(sleepBefore));
                    for (int i = leftRange; i < leftRange + random.nextInt(rightRange - leftRange); i++)
                    {
                        Integer old = IntIntTable.get(i);
                        if (old == null)
                        {
                            old = 0;
                            IntIntTable.add(i, old);
                        }
                        int change = random.nextInt(100);
                        if (random.nextBoolean())
                        {
                            IntIntTable.put(i, old + change);
                            addTotal.addAndGet(change);
                        }
                        else
                        {
                            IntIntTable.put(i, old - change);
                            subTotal.addAndGet(change);
                        }
                    }
                    Thread.sleep(random.nextInt(sleepAfter));
                    countDownLatch.countDown();
                    return true;
                }
            }.submit();
        }

        countDownLatch.await();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                Random random = new Random();
                for (int i = leftRange; i < rightRange - leftRange; i++)
                {
                    Integer old = IntIntTable.get(i);
                    if (old != null)
                    {
                        newTotal.addAndGet(old);
                    }
                }
                return true;
            }
        }.call();

        Assert.assertEquals(oldTotal.get(), newTotal.get() - addTotal.get() + subTotal.get());

        Assert.assertEquals(LockOrderException.COUNT.get(), 0);

    }

    @Test
    public void testLockInterruptibly() throws Exception
    {
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                IntIntTable.get(1);
                Thread.sleep(100_000);
                return true;
            }
        }.submit();

        Thread.sleep(100);
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                IntIntTable.get(1);
                Thread.sleep(100_000);
                return true;
            }
        }.submit();
        Ocean.getInstance().stop();
        System.out.println("ok");
    }

    @Test
    public void testDeadLock()
    {
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                IntIntTable.get(1);
                Thread.sleep(1000);
                IntIntTable.get(2);
                return true;
            }
        }.submit();

        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                IntIntTable.get(2);
                Thread.sleep(1000);
                IntIntTable.get(1);
                return true;
            }
        }.submit();
    }

    @Test
    public void testLockCheck()
    {
        new Procedure()
        {
            @Override
            protected boolean process() throws Exception
            {
                IntIntTable.get(1);
                AccountFileTable.get("2");
                return true;
            }
        }.submit();

    }

    @Test
    public void testLockOrderCfg()
    {
        Conf config = null;
        try (InputStream is = new FileInputStream("config.yaml"))
        {
            Yaml yaml = new Yaml();
            config = yaml.loadAs(is, Conf.class);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            Assert.fail(e.getMessage());
        }
        LockOrderChecker.INSTANCE.initializeLockIdMap(config);
    }
}
