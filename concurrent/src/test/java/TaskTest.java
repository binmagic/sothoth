import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import sothoth.concurrent.Task;
import sothoth.concurrent.TaskQueue;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TaskTest
{
    private static class SampleTask extends Task
    {
        private final boolean runnable;
        private boolean exec;
        private boolean discard;
        private boolean done;

        public SampleTask(String key, boolean runnable)
        {
            super(key);
            this.runnable = runnable;
        }

        @Override
        protected void exec() throws Exception
        {
            exec = true;
        }

        @Override
        protected boolean runnable()
        {
            return runnable;
        }

        @Override
        protected void discard()
        {
            discard = true;
        }

        @Override
        protected void done()
        {
            done = true;
        }
    }

    private ExecutorService executor;
    private TaskQueue taskQueue;

    @Before
    public void setup()
    {
        executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
        taskQueue = new TaskQueue(executor);
    }

    @After
    public void teardown()
    {
        executor.shutdown();
    }

    /**
     * 验证正常执行Task的流程
     */
    @Test
    public void testNormalTask() throws InterruptedException
    {
        SampleTask task = new SampleTask("test_task", true);
        taskQueue.enqueue(task);

        Thread.sleep(1);

        Assert.assertTrue(task.exec);
        Assert.assertTrue(task.done);
        Assert.assertFalse(task.discard);
    }

    /**
     * 验证Task不可执行的流程
     */
    @Test
    public void testUnRunnableTask() throws InterruptedException
    {
        SampleTask task = new SampleTask("test_task", false);
        taskQueue.enqueue(task);

        Thread.sleep(1);

        Assert.assertFalse(task.exec);
        Assert.assertTrue(task.done);
        Assert.assertTrue(task.discard);
    }

    /**
     * 验证Task执行过程中抛出违例的流程
     */
    @Test
    public void testExceptionTask() throws InterruptedException
    {
        class ExceptionTask extends Task
        {
            private boolean done;

            public ExceptionTask(String key)
            {
                super(key);
            }

            @Override
            protected void exec() throws Exception
            {
                throw new Exception();
            }

            @Override
            protected void done()
            {
                done = true;
            }
        }

        ExceptionTask task = new ExceptionTask(null);
        taskQueue.enqueue(task);

        Thread.sleep(1);

        Assert.assertTrue(task.done);
    }
}
