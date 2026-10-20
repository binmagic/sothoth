package sothoth.ocean;

import org.junit.Assert;
import org.junit.Test;
import sothoth.test.ocean.bean.TestBean;
import sothoth.test.ocean.table.TestMemoryTable;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 演示add，put，replace，set，remove，del和insert操作的作用和彼此差异
 */
public class ProcedureTest extends AbstractOceanTest
{
    /**
     * 添加记录后可以正确获取和查询字段内容
     */
    @Test
    public void testAddRecord()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();
        TestBean bean = new TestBean();
        addBean(tableKey, bean);
        TestBean resultBean = TestMemoryTable.getNoLock(tableKey);

        Assert.assertEquals(bean, resultBean);
        Assert.assertEquals(tableKey, resultBean.getTableKey__());
    }

    /**
     * 记录不能重复添加（用add方式添加）
     */
    @Test
    public void testAddRecordAgain()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();
        TestBean bean1 = new TestBean();
        addBean(tableKey, bean1);
        TestBean bean2 = new TestBean();
        addBean(tableKey, bean2);

        TestBean resultBean = TestMemoryTable.getNoLock(tableKey);
        Assert.assertNotEquals(bean1, bean2);
        Assert.assertEquals(bean1, resultBean);
    }

    /**
     * put方法在记录不存在时添加记录，在记录已存在时更新记录
     */
    @Test
    public void testPutRecord()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();

        TestBean bean1 = new TestBean();
        putBean(tableKey, bean1);
        TestBean result1 = TestMemoryTable.getNoLock(tableKey);

        TestBean bean2 = new TestBean();
        putBean(tableKey, bean2);
        TestBean result2 = TestMemoryTable.getNoLock(tableKey);

        Assert.assertNotEquals(bean1, bean2);
        Assert.assertEquals(bean1, result1);
        Assert.assertEquals(bean2, result2);
    }

    /**
     * replace方法在记录已存在时会更新记录
     */
    @Test
    public void testReplaceRecord()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();
        TestBean bean1 = new TestBean();
        addBean(tableKey, bean1);
        TestBean bean2 = new TestBean();
        replaceBean(tableKey, bean2);
        TestBean result = TestMemoryTable.getNoLock(tableKey);

        Assert.assertNotEquals(bean1, bean2);
        Assert.assertEquals(bean2, result);
    }

    /**
     * replace方法在记录不存在时不能更新记录，结果时记录仍然不存在
     */
    @Test
    public void testReplaceRecordError()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();
        TestBean bean = new TestBean();
        replaceBean(tableKey, bean);
        TestBean result = TestMemoryTable.getNoLock(tableKey);

        Assert.assertNull(result);
    }

    /**
     * set方法在记录不存在时添加记录，在记录已存在时更新记录，这方面的行为模式与put相同
     */
    @Test
    public void testSetRecord()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();

        TestBean bean1 = new TestBean();
        setBean(tableKey, bean1);
        TestBean result1 = TestMemoryTable.getNoLock(tableKey);

        TestBean bean2 = new TestBean();
        setBean(tableKey, bean2);
        TestBean result2 = TestMemoryTable.getNoLock(tableKey);

        Assert.assertNotEquals(bean1, bean2);
        Assert.assertEquals(bean1, result1);
        Assert.assertEquals(bean2, result2);
    }

    /**
     * remove方法会删除已有的记录
     */
    @Test
    public void testRemoveRecord()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();
        TestBean bean1 = new TestBean();
        addBean(tableKey, bean1);
        removeBean(tableKey);

        TestBean result = TestMemoryTable.getNoLock(tableKey);
        Assert.assertNull(result);
    }

    /**
     * del方法会删除已有的记录
     */
    @Test
    public void testDelRecord()
    {
        long tableKey = ThreadLocalRandom.current().nextLong();
        TestBean bean1 = new TestBean();
        addBean(tableKey, bean1);
        delBean(tableKey);

        TestBean result = TestMemoryTable.getNoLock(tableKey);
        Assert.assertNull(result);
    }

    /**
     * insert方法无需指定key就可以添加一条记录，它的返回值时系统自动分配的key
     */
    @Test
    public void testInsertRecord()
    {
        final TestBean bean = new TestBean();
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                long key = TestMemoryTable.insert(bean);
                bean.setTableKey__(key);
                return true;
            }
        }.call();
        TestBean result = TestMemoryTable.getNoLock(bean.getTableKey__());
        Assert.assertSame(bean, result);
    }

    /**
     * 结果监听器（Procedure.Result.onCommit）触发时，本次事务的写入必须已经对其他线程可见。
     * <br>
     * 对应线上事故：SCreateRole 回包后客户端立刻发 CLoginRole，落在另一个 Ocean-Task 线程上。
     * 若发布（trans.finish -> table.commit -> putRecord）排在结果通知之后，
     * 那条请求会命中发布前的旧负缓存读到 null。
     * <br>
     * 注意必须换一个线程读：本线程的 localCache 里还留着记录，自己读自己永远是可见的。
     */
    @Test
    public void testCommitPublishedBeforeResultListener() throws Exception
    {
        final long tableKey = ThreadLocalRandom.current().nextLong();
        final TestBean bean = new TestBean();
        final AtomicReference<TestBean> seenByOtherThread = new AtomicReference<>();
        final CountDownLatch readDone = new CountDownLatch(1);
        final ExecutorService reader = Executors.newSingleThreadExecutor();

        Procedure.Result listener = new Procedure.Result()
        {
            @Override
            public void onCommit()
            {
                try
                {
                    seenByOtherThread.set(reader.submit(() -> TestMemoryTable.getNoLock(tableKey)).get(10, TimeUnit.SECONDS));
                }
                catch (Exception e)
                {
                    throw new RuntimeException(e);
                }
                finally
                {
                    readDone.countDown();
                }
            }

            @Override
            public void onRollback()
            {
            }
        };

        Procedure.addResultListener(listener);
        try
        {
            new Procedure()
            {
                @Override
                protected boolean process()
                {
                    return TestMemoryTable.add(tableKey, bean);
                }
            }.call();
        }
        finally
        {
            Procedure.removeResultListener(listener);
            reader.shutdown();
        }

        Assert.assertTrue("结果监听器未被触发", readDone.await(10, TimeUnit.SECONDS));
        Assert.assertSame("回包时写入尚未对其他线程可见", bean, seenByOtherThread.get());
    }

    private static void addBean(long beanKey, TestBean bean)
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return TestMemoryTable.add(beanKey, bean);
            }
        }.call();
    }

    private static void putBean(long beanKey, TestBean bean)
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                TestMemoryTable.put(beanKey, bean);
                return true;
            }
        }.call();
    }

    private static void replaceBean(long beanKey, TestBean bean)
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                return TestMemoryTable.replace(beanKey, bean);
            }
        }.call();
    }

    private static void setBean(long beanKey, TestBean bean)
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                TestMemoryTable.set(beanKey, bean);
                return true;
            }
        }.call();
    }

    private static void removeBean(long beanKey)
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                TestMemoryTable.remove(beanKey);
                return true;
            }
        }.call();
    }

    private static void delBean(long beanKey)
    {
        new Procedure()
        {
            @Override
            protected boolean process()
            {
                TestMemoryTable.del(beanKey);
                return true;
            }
        }.call();
    }
}
