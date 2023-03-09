package sothoth.concurrent;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;

public class ActuatorTest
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

    private AsyncActuator asyncActuator;

    @Before
    public void setup()
    {
        ExecutorService executor = Executors.newFixedThreadPool(20);
        asyncActuator = new AsyncActuator();
        asyncActuator.init(200, 3, executor);
    }

    @After
    public void teardown()
    {
        try
        {
            asyncActuator.shutdown();
        }
        catch (InterruptedException e)
        {
            e.printStackTrace();
        }
    }

    /**
     * 验证相同QueueKey的任务不会并发执行，因为它们被放入同一个TaskQueue
     */
    @Test
    public void testSameQueueTask() throws InterruptedException
    {
        Data data = new Data();
        int num = 10000;
        for (int i = 0; i < num; i++)
        {
            Task task = new IncDataTask(null, data);
            asyncActuator.addQueueTask("inc_data", task);
        }

        Thread.sleep(100);

        Assert.assertEquals(num, data.number);
    }

    /**
     * 如果随意指定QueueKey，任务会被放入不同的队列，几乎一定会产生并发错误
     */
    @Test
    public void testManyQueueTask() throws InterruptedException
    {
        Data data = new Data();
        int num = 10000;
        for (int i = 0; i < num; i++)
        {
            Task task = new IncDataTask(null, data);
            int randomInt = ThreadLocalRandom.current().nextInt();
            asyncActuator.addQueueTask(Integer.toString(randomInt), task);
        }

        Thread.sleep(100);

        Assert.assertNotEquals(num, data.number);
    }

    /**
     * 如果添加任务时不指定QueueKey，任务会被直接加入线程池，几乎一定会产生并发错误
     */
    @Test
    public void testQueueTaskWithoutQueueKey() throws InterruptedException
    {
        Data data = new Data();
        final int num = 10000;
        for (int i = 0; i < num; i++)
        {
            Task task = new IncDataTask(null, data);
            asyncActuator.addQueueTask(null, task);
        }

        Thread.sleep(100);

        Assert.assertNotEquals(num, data.number);
    }

    /**
     * 验证高耗时任务不会影响普通任务。先添加一个高耗时任务，再添加10000个普通任务，稍后验证普通任务全部执行完毕了。
     */
    @Test
    public void testSlowTaskRightAdd() throws InterruptedException
    {
        asyncActuator.addSlowTask("any_key", () -> {
            try
            {
                Thread.sleep(1000);
            }
            catch (InterruptedException e)
            {
                e.printStackTrace();
            }
        });
        Data data = new Data();
        final int num = 10000;
        for (int i = 0; i < num; i++)
        {
            Task task = new IncDataTask(null, data);
            int randomInt = ThreadLocalRandom.current().nextInt();
            asyncActuator.addQueueTask(Integer.toString(randomInt), task);
        }

        Thread.sleep(100);
        Assert.assertEquals(0, asyncActuator.taskQueueSummary().getSum());
    }

    /**
     * 如果把高耗时任务放入普通任务队列，普通任务会被卡住，需要很长时间才能执行完
     */
    @Test
    public void testSlowTaskWrongAdd() throws InterruptedException
    {
        asyncActuator.addQueueTask("any_key", () -> {
            try
            {
                Thread.sleep(1000);
            }
            catch (InterruptedException e)
            {
                e.printStackTrace();
            }
        });
        Data data = new Data();
        final int num = 10000;
        for (int i = 0; i < num; i++)
        {
            Task task = new IncDataTask(null, data);
            int randomInt = ThreadLocalRandom.current().nextInt();
            asyncActuator.addQueueTask(Integer.toString(randomInt), task);
        }

        Thread.sleep(100);
        Assert.assertNotEquals(0, asyncActuator.taskQueueSummary().getSum());

        Thread.sleep(1000);
        Assert.assertEquals(0, asyncActuator.taskQueueSummary().getSum());
    }
}
