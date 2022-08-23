package concurrent;

import org.apache.log4j.Logger;

import java.util.stream.Stream;

/**
 * 使用100个队列分散保存任务，尽量避免前面的任务阻塞后面的任务。
 * <br>
 * 必须顺序执行的任务，通过传入相同的key确保放入同一个队列。
 */
public class AsyncActuator implements SerializedRunnableExecutor
{
    @SuppressWarnings("checkstyle:ConstantName")
    private static final Logger logger = Logger.getLogger("ocean");
    @SuppressWarnings("checkstyle:ConstantName")
    public static final AsyncActuator instance = new AsyncActuator();
    private RunnableExecutor taskExecutor;
    private TaskQueue[] taskQueues;
    /**
     * 专门保存耗时操作的队列
     */
    private TaskQueue[] slowTaskQueues;

    public static AsyncActuator getInstance()
    {
        return instance;
    }

    @SuppressWarnings("checkstyle:HiddenField")
    public void startQueueHandler(int num)
    {
        AsyncTaskService taskExecutor = new AsyncTaskService();
        taskExecutor.init(num, "Ocean-Task-");
        this.taskExecutor = taskExecutor;

        taskQueues = Stream.generate(this::createTaskQueue).limit(100).toArray(TaskQueue[]::new);
        int slowQueueNum = num - 2;
        if (slowQueueNum <= 0)
        {
            slowQueueNum = 1;
        }
        slowTaskQueues = Stream.generate(this::createTaskQueue).limit(slowQueueNum).toArray(TaskQueue[]::new);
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
            taskExecutor.execute(runnable);
        }
        else
        {
            Task task = new DefaultTask(queueKey.toString(), runnable);
            addQueueTask(queueKey, task, taskQueues);
        }
    }

    @Override
    public void addSlowTask(Object queueKey, Runnable runnable)
    {
        if (queueKey == null)
        {
            taskExecutor.execute(runnable);
        }
        else
        {
            Task task = new DefaultTask(queueKey.toString(), runnable);
            addQueueTask(queueKey, task, slowTaskQueues);
        }
    }

    @Override
    public void shutdown() throws InterruptedException
    {
        if (taskExecutor != null)
        {
            taskExecutor.shutdown();
        }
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
