package sothoth.concurrent;

import java.util.concurrent.ExecutorService;

/**
 * 其主要特点是确保相同serializedKey的runnable不会并发执行
 */
public interface SerializedRunnableExecutor
{
    /**
     * 把需要异步执行的任务提交到队列里，相同queueKey的任务必须在同一个队列里排队，避免并发执行
     *
     * @param queueKey 用于指定队列的Key
     * @param runnable 异步任务
     */
    void addQueueTask(Object queueKey, Runnable runnable);

    void addQueueTask(Object queueKey, Task task);

    /**
     * 专门提交执行耗时很长的任务
     *
     * @param queueKey 队列主键，客户端可以指定队列，可以为null，则任意分配队列
     * @param runnable 具体的需要异步执行的任务
     */
    default void addSlowTask(Object queueKey, Runnable runnable)
    {
        addQueueTask(queueKey, runnable);
    }

    default void addSlowTask(Object queueKey, Task task)
    {
        addQueueTask(queueKey, task);
    }

    void shutdown() throws InterruptedException;

    default ExecutorService getExecutor()
    {
        return null;
    }
}
