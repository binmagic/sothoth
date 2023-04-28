package sothoth.concurrent;

import meta.common.util.concurrent.NameThreadFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.IntSummaryStatistics;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * 使用100个队列分散保存任务，尽量避免前面的任务阻塞后面的任务。
 * <br>
 * 必须顺序执行的任务，通过传入相同的key确保放入同一个队列。
 */
public class AsyncActuator implements SerializedRunnableExecutor
{
    private static final Logger LOGGER = LoggerFactory.getLogger("concurrent");
    private ExecutorService taskExecutor;
    private TaskQueue[] taskQueues;
    /**
     * 专门保存耗时操作的队列
     */
    private TaskQueue[] slowTaskQueues;

    public void init(int taskQueueNum, int slowTaskQueueNum, ExecutorService executor)
    {
        this.taskExecutor = executor;
        taskQueues = Stream.generate(this::createTaskQueue).limit(taskQueueNum).toArray(TaskQueue[]::new);
        slowTaskQueues = Stream.generate(this::createTaskQueue).limit(slowTaskQueueNum).toArray(TaskQueue[]::new);
    }

    public void init(int taskQueueNum, int slowTaskQueueNum)
    {
        init(taskQueueNum, slowTaskQueueNum, Executors.newFixedThreadPool(100, new NameThreadFactory("ocean-unnamed-thread")));
    }

    private TaskQueue createTaskQueue()
    {
        return new TaskQueue(taskExecutor);
    }

    private void addQueueTask(Object queueKey, Task task, TaskQueue[] taskQueues)
    {
        int index = Math.abs(this.hash(queueKey)) % taskQueues.length;
        taskQueues[index].enqueue(task);
    }

    @Override
    public void addQueueTask(Object queueKey, Task task)
    {
        if (queueKey == null)
        {
            taskExecutor.execute(task);
        }
        else
        {
            addQueueTask(queueKey, task, taskQueues);
        }
    }

    @Override
    public void addQueueTask(Object queueKey, Runnable runnable)
    {
        if (queueKey == null)
        {
            // taskExecutor.execute(runnable);
            taskExecutor.execute(new DefaultTask(null, runnable));
        }
        else
        {
            Task task = new DefaultTask(queueKey.toString(), runnable);
            addQueueTask(queueKey, task, taskQueues);
        }
    }

    @Override
    public void addSlowTask(Object queueKey, Task task)
    {
        if (queueKey == null)
        {
            queueKey = task.toString();
        }
        addQueueTask(queueKey, task, slowTaskQueues);
    }

    @Override
    public void addSlowTask(Object queueKey, Runnable runnable)
    {
        if (queueKey == null)
        {
            queueKey = runnable.toString();
        }
        addQueueTask(queueKey, new DefaultTask(null, runnable), slowTaskQueues);
    }

    @Override
    public void shutdown() throws InterruptedException
    {
        if (taskExecutor != null)
        {
            taskExecutor.shutdown();
            if (taskExecutor.awaitTermination(1, TimeUnit.SECONDS))
            {
                LOGGER.info("shutdown procedure executor success");
            }
        }
    }

    /**
     * 查询当前队列里所有待处理任务的统计信息
     */
    public IntSummaryStatistics taskQueueSummary()
    {
        return Arrays.stream(taskQueues).mapToInt(TaskQueue::size).summaryStatistics();
    }

    private int hash(Object k)
    {
        int h = 0;
        h ^= k.hashCode();
        h ^= (h >>> 20) ^ (h >>> 12);
        int result = h ^ (h >>> 7) ^ (h >>> 4);
        return Math.abs(result);
    }

    private static class DefaultTask extends Task
    {
        private final Runnable runnable;

        private DefaultTask(String key, Runnable runnable)
        {
            super(key);
            this.runnable = runnable;
        }

        @Override
        protected void exec()
        {
            runnable.run();
        }
    }
}
