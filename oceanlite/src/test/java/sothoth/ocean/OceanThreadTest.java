package sothoth.ocean;

import org.junit.Assert;
import org.junit.Test;

/**
 * 关于Ocean-lite所使用的线程模型的测试
 */
public class OceanThreadTest extends AbstractOceanTest
{
    private static class ThreadProcedure extends Procedure
    {
        private boolean done;
        private long startTime;
        private long threadId;

        @Override
        protected boolean process() throws Exception
        {
            done = true;
            startTime = System.currentTimeMillis();
            threadId = Thread.currentThread().getId();
            return false;
        }
    }

    /**
     * procedure#call()是在当前线程里立即执行
     */
    @Test
    public void testCallProcedure()
    {
        final long startTime = System.currentTimeMillis();
        ThreadProcedure procedure = new ThreadProcedure();
        procedure.call();

        Assert.assertTrue(procedure.done);
        Assert.assertEquals(Thread.currentThread().getId(), procedure.threadId);
        Assert.assertTrue(procedure.startTime - startTime < 10);
    }

    /**
     * procedure#submit()是放到线程池里立即执行
     */
    @Test
    public void testSubmitProcedure() throws InterruptedException
    {
        final long startTime = System.currentTimeMillis();
        ThreadProcedure procedure = new ThreadProcedure();
        procedure.submit();

        Thread.sleep(10);

        Assert.assertTrue(procedure.done);
        Assert.assertNotEquals(Thread.currentThread().getId(), procedure.threadId);
        Assert.assertTrue(procedure.startTime - startTime < 10);
    }

    /**
     * 如果希望Procedure被延时执行，应该使用procedure#schedule()方法，procedure在线程池里执行
     */
    @Test
    public void testDelayProcedure() throws InterruptedException
    {
        final long startTime = System.currentTimeMillis();
        ThreadProcedure procedure = new ThreadProcedure();
        procedure.schedule(50);

        Thread.sleep(80);

        Assert.assertTrue(procedure.done);
        Assert.assertNotEquals(Thread.currentThread().getId(), procedure.threadId);
        Assert.assertTrue(procedure.startTime - startTime >= 50);
    }
}
