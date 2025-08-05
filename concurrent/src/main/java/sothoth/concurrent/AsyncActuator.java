package sothoth.concurrent;

import meta.common.util.concurrent.NameThreadFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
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
    private final AtomicInteger taskIndex = new AtomicInteger();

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
        if (task.getTaskQueue() != null)
        {
            task.getTaskQueue().enqueue(task);
        }
        else
        {
            int index = Math.abs(this.hash(queueKey)) % taskQueues.length;
            taskQueues[index].enqueue(task);
        }
    }

    @Override
    public void addQueueTask(Object queueKey, Task task)
    {
        if (queueKey == null)
        {
            queueKey = task;
        }
        addQueueTask(queueKey, task, taskQueues);
    }

    @Override
    public void addQueueTask(Object queueKey, Runnable runnable)
    {
        if (queueKey == null)
        {
            queueKey = runnable;
        }
        addQueueTask(queueKey, new DefaultTask("Default-" + taskIndex.incrementAndGet(), runnable), taskQueues);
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
            queueKey = runnable;
        }
        addQueueTask(queueKey, new DefaultTask(queueKey.toString(), runnable), slowTaskQueues);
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

    @Override
    public ExecutorService getExecutor()
    {
        return this.taskExecutor;
    }

    /**
     * 查询耗时任务队列里有多少个任务
     *
     * @param queueKey 队列的key，用来计算索引
     * @return 任务数量
     */
    public int getSlowTaskSize(Object queueKey)
    {
        return getTaskSize(queueKey, slowTaskQueues);
    }

    /**
     * 查询普通任务队列里有多少个任务
     *
     * @param queueKey 队列的key，用来计算索引
     * @return 任务数量
     */
    public int getTaskSize(Object queueKey)
    {
        return getTaskSize(queueKey, taskQueues);
    }

    private int getTaskSize(Object queueKey, TaskQueue[] taskQueues)
    {
        int index = Math.abs(this.hash(queueKey)) % taskQueues.length;
        return taskQueues[index].size();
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

    /**
     * 查询当前队列里所有待处理任务的统计信息
     */
    public IntSummaryStatistics taskQueueSummary()
    {
        return Arrays.stream(taskQueues).mapToInt(TaskQueue::size).summaryStatistics();
    }

    private List<Task> getExecutingTasks(TaskQueue[] taskQueues)
    {
        return Arrays.stream(taskQueues).filter(TaskQueue::isRunning).map(TaskQueue::firstTask).filter(Objects::nonNull).collect(Collectors.toList());
    }

    /**
     * 查询当前普通任务队列里，正在执行的任务
     */
    public List<Task> getExecutingTasks()
    {
        return getExecutingTasks(taskQueues);
    }

    /**
     * 查询当前慢任务队列里，正在执行的任务
     */
    public List<Task> getExecutingSlowTasks()
    {
        return getExecutingTasks(slowTaskQueues);
    }

    public List<Task> getAllExecutingTasks()
    {
        List<Task> executingTasks = getExecutingTasks(taskQueues);
        executingTasks.addAll(getExecutingTasks(slowTaskQueues));
        return executingTasks;
    }
}
