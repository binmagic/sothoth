package sothoth.concurrent;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

public class TaskQueue
{
    private Executor executor;
    private ConcurrentLinkedQueue<Task> queue = new ConcurrentLinkedQueue<>();
    private AtomicBoolean isRunning = new AtomicBoolean(false);

    public TaskQueue(Executor executor)
    {
        this.executor = executor;
    }

    /**
     * add the task and try to execute the next task.
     */
    public void enqueue(Task task)
    {
        task.setTaskQueue(this);
        this.queue.offer(task);

        if (this.isRunning.compareAndSet(false, true))
        {
            this.execNext();
        }
    }

    private Runnable execNext()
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
        return next;
    }

    void dequeue()
    {
        Task task = this.queue.poll();
        task.setTaskQueue(null);
        this.execNext();
    }

    int size()
    {
        return queue.size();
    }
}
