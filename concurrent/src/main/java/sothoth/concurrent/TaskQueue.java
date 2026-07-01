package sothoth.concurrent;

import meta.common.util.TimeUtils;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class TaskQueue
{
    private final Executor executor;
    private final AtomicInteger pendingCount;
    private long lastActiveTime;
    private final ConcurrentLinkedQueue<Task> queue = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean isRunning = new AtomicBoolean(false);

    public TaskQueue(Executor executor)
    {
        this(executor, null);
    }

    public TaskQueue(Executor executor, AtomicInteger pendingCount)
    {
        this.executor = executor;
        this.pendingCount = pendingCount;
    }

    /**
     * add the task and try to execute the next task.
     */
    public void enqueue(Task task)
    {
        if (pendingCount != null)
        {
            pendingCount.incrementAndGet();
        }
        lastActiveTime = TimeUtils.timeMills();
        task.setTaskQueue(this);
        this.queue.offer(task);

        if (this.isRunning.compareAndSet(false, true))
        {
            this.execNext();
        }
    }

    private void execNext()
    {
        Runnable next = this.queue.peek();
        if (next != null)
        {
            executor.execute(next);
        }
        else
        {
            this.isRunning.set(false);
            //double check
            next = this.queue.peek();
            if (next != null && this.isRunning.compareAndSet(false, true))
            {
                executor.execute(next);
            }
        }
    }

    void dequeue()
    {
        this.queue.poll();
        if (pendingCount != null)
        {
            pendingCount.decrementAndGet();
        }
        this.execNext();
    }

    int size()
    {
        return queue.size();
    }

    public boolean isRunning()
    {
        return isRunning.get();
    }

    /**
     * Get the first task in the queue without removing it.
     *
     * @return the first task or null if the queue is empty.
     */
    public Task firstTask()
    {
        return this.queue.peek();
    }

    public long getLastActiveTime()
    {
        return lastActiveTime;
    }
}
