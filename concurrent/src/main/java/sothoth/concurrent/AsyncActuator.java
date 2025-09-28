package sothoth.concurrent;

import meta.common.util.TimeUtils;
import meta.common.util.concurrent.NameThreadFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.stream.Collectors;

/**
 * 使用100个队列分散保存任务，尽量避免前面的任务阻塞后面的任务。
 * <br>
 * 必须顺序执行的任务，通过传入相同的key确保放入同一个队列。
 */
public class AsyncActuator implements SerializedRunnableExecutor
{
    private static final Logger LOGGER = LoggerFactory.getLogger("concurrent");
    private ExecutorService taskExecutor;
    private ScheduledExecutorService scheduledExecutorService;
    private final AtomicInteger taskIndex = new AtomicInteger();
    private int cleanPeriod = 3;
    private int emptyTaskQueueCleanTime = 5;
    private Map<String, TaskQueue> taskQueueMap = new java.util.concurrent.ConcurrentHashMap<>();
    private Map<String, TaskQueue> slowTaskQueueMap = new java.util.concurrent.ConcurrentHashMap<>();
    private int maxQueueSize = 0;
    private int maxSlowQueueSize = 0;

    private ReadWriteLock rwLockForRemoveInactiveEmptyQueue = new java.util.concurrent.locks.ReentrantReadWriteLock();//保护队列map的删除过程
    private ReadWriteLock rwLockForRemoveInactiveEmptySlowQueue = new java.util.concurrent.locks.ReentrantReadWriteLock();//保护队列map的删除过程

    private void getOrCreateTaskQueueAndEnqueue(Object key, boolean slow, Task task)
    {
        Map<String, TaskQueue> map = slow ? slowTaskQueueMap : taskQueueMap;
        ReadWriteLock rwLock = slow ? rwLockForRemoveInactiveEmptySlowQueue : rwLockForRemoveInactiveEmptyQueue;
        rwLock.readLock().lock();
        try
        {
            map.computeIfAbsent(key.toString(), k -> new TaskQueue(taskExecutor)).enqueue(task);
        }
        finally
        {
            rwLock.readLock().unlock();
        }
    }

    public void cleaEmptyTaskQueue()
    {
        doCleanEmptyQueue(taskQueueMap, rwLockForRemoveInactiveEmptyQueue);
        doCleanEmptyQueue(slowTaskQueueMap, rwLockForRemoveInactiveEmptySlowQueue);
    }

    private void doCleanEmptyQueue(Map<String, TaskQueue> taskQueueMap, ReadWriteLock rwLock)
    {   //先收集要删除的key，避免长时间占用读锁
        AtomicReference<String> maxKey = new AtomicReference<>();
        AtomicInteger maxSize = new AtomicInteger();
        Set<String> removedKeys = new HashSet<>();
        taskQueueMap.entrySet().iterator().forEachRemaining(entry -> {
            if (maxSize.get() < entry.getValue().size())
            {
                maxSize.set(entry.getValue().size());
                maxKey.set(entry.getKey());
            }
            if (isInactiveEmptyQueue(entry.getValue()))
            {
                removedKeys.add(entry.getKey());
            }
        });
        if (taskQueueMap == this.taskQueueMap)
        {
            maxQueueSize = maxSize.get();
            if (maxSize.get() != 0)
            {
                LOGGER.info("taskQueue common in wait, key={}, size={}", maxKey.get(), maxSize.get());
            }
        }
        else
        {
            maxSlowQueueSize = maxSize.get();
            if (maxSize.get() != 0)
            {
                LOGGER.info("taskQueue slow in wait, key={}, size={}", maxKey.get(), maxSize.get());
            }
        }

        if (removedKeys.isEmpty())
        {
            return;
        }
        rwLock.writeLock().lock();
        try
        {
            for (String key : removedKeys)
            {
                taskQueueMap.computeIfPresent(key, (k, v) -> {
                    if (isInactiveEmptyQueue(v))
                    {   // 再检查一次
                        return null;
                    }
                    return v;
                });
            }
        }
        finally
        {
            rwLock.writeLock().unlock();
        }
    }

    private boolean isInactiveEmptyQueue(TaskQueue taskQueue)
    {   // 超过x分钟没有新任务进来，并且队列里没有任务了
        return taskQueue.size() <= 0 && taskQueue.getLastActiveTime() < TimeUtils.timeMills() - TimeUnit.MINUTES.toMillis(emptyTaskQueueCleanTime);
    }

    public void init(int taskQueueNum, int slowTaskQueueNum, ExecutorService executor)
    {
        this.taskExecutor = executor;
        scheduledExecutorService = Executors.newSingleThreadScheduledExecutor(new NameThreadFactory("empty-task-queue-clean-thread"));
        scheduledExecutorService.scheduleAtFixedRate(this::cleaEmptyTaskQueue, cleanPeriod, cleanPeriod, TimeUnit.MINUTES);
    }

    public void init(int taskQueueNum, int slowTaskQueueNum)
    {
        init(taskQueueNum, slowTaskQueueNum, Executors.newFixedThreadPool(100, new NameThreadFactory("ocean-unnamed-thread")));
    }

    private TaskQueue createTaskQueue()
    {
        return new TaskQueue(taskExecutor);
    }

    private void doAddQueueTask(Object queueKey, Task task, boolean slow)
    {
        if (task.getTaskQueue() != null)
        {
            task.getTaskQueue().enqueue(task);
        }
        else
        {
            getOrCreateTaskQueueAndEnqueue(queueKey, slow, task);
        }
    }

    @Override
    public void addQueueTask(Object queueKey, Task task)
    {
        if (queueKey == null)
        {
            taskExecutor.submit(task);
            return;
        }
        doAddQueueTask(queueKey, task, false);
    }

    @Override
    public void addQueueTask(Object queueKey, Runnable runnable)
    {
        if (queueKey == null)
        {
            taskExecutor.submit(runnable);
            return;
        }
        doAddQueueTask(queueKey, new DefaultTask("Default-" + taskIndex.incrementAndGet(), runnable), false);
    }

    @Override
    public void addSlowTask(Object queueKey, Task task)
    {
        if (queueKey == null)
        {
            taskExecutor.submit(task);
            return;
        }
        doAddQueueTask(queueKey, task, true);
    }

    @Override
    public void addSlowTask(Object queueKey, Runnable runnable)
    {
        if (queueKey == null)
        {
            taskExecutor.submit(runnable);
            return;
        }
        doAddQueueTask(queueKey, new DefaultTask(queueKey.toString(), runnable), true);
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
        if (scheduledExecutorService != null)
        {
            scheduledExecutorService.shutdown();
            if (scheduledExecutorService.awaitTermination(1, TimeUnit.SECONDS))
            {
                LOGGER.info("shutdown scheduled executor success");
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
        return (int)taskQueueMap.values().stream().mapToInt(TaskQueue::size).summaryStatistics().getSum();
    }

    /**
     * 查询普通任务队列里有多少个任务
     *
     * @param queueKey 队列的key，用来计算索引
     * @return 任务数量
     */
    public int getTaskSize(Object queueKey)
    {
        TaskQueue taskQueue = taskQueueMap.computeIfPresent(queueKey.toString(), (k, v) -> v);
        return taskQueue == null ? 0 : taskQueue.size();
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
        return taskQueueMap.values().stream().filter(q -> q.size() > 0).mapToInt(TaskQueue::size).summaryStatistics();
    }

    private List<Task> getExecutingTasks(Map<String, TaskQueue> taskQueueMap)
    {
        return taskQueueMap.values().stream().filter(TaskQueue::isRunning).map(TaskQueue::firstTask).filter(Objects::nonNull).collect(Collectors.toList());
    }

    /**
     * 查询当前普通任务队列里，正在执行的任务
     */
    public List<Task> getExecutingTasks()
    {
        return getExecutingTasks(taskQueueMap);
    }

    /**
     * 查询当前慢任务队列里，正在执行的任务
     */
    public List<Task> getExecutingSlowTasks()
    {
        return getExecutingTasks(slowTaskQueueMap);
    }

    public List<Task> getAllExecutingTasks()
    {
        List<Task> executingTasks = getExecutingTasks(taskQueueMap);
        executingTasks.addAll(getExecutingTasks(slowTaskQueueMap));
        return executingTasks;
    }

    public int getMaxQueueSize()
    {
        return maxQueueSize;
    }

    public int getMaxSlowQueueSize()
    {
        return maxSlowQueueSize;
    }
}
