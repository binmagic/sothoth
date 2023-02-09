package sothoth.concurrent;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TaskQueueTest
{
    private static class Data
    {
        private int number;

        private void inc()
        {
            number++;
        }
    }

    private static class IncDataTask extends Task
    {
        private Data data;

        private IncDataTask(String key, Data data)
        {
            super(key);
            this.data = data;
        }

        @Override
        protected void exec()
        {
            data.inc();
        }
    }

    private ExecutorService executor;
    private TaskQueue taskQueue;

    @Before
    public void setup()
    {
        executor = Executors.newFixedThreadPool(20);
        taskQueue = new TaskQueue(executor);
    }

    @After
    public void teardown()
    {
        executor.shutdown();
    }

    /**
     * 验证放入同一个队列的任务被顺序执行，即使线程池中有多个线程，也不会并发执行
     */
    @Test
    public void executeOrderTest() throws InterruptedException
    {
        Data data = new Data();
        int num = 10000;
        for (int i = 0; i < num; i++)
        {
            Task task = new IncDataTask(null, data);
            taskQueue.enqueue(task);
        }

        Thread.sleep(100);

        Assert.assertEquals(num, data.number);
    }
}
