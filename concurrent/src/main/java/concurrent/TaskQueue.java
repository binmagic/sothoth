package concurrent;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

class TaskQueue
{
    private RunnableExecutor taskExecutor;
    private ConcurrentLinkedQueue<Task> queue = new ConcurrentLinkedQueue<>();
    private AtomicBoolean isRunning = new AtomicBoolean(false);

    TaskQueue(RunnableExecutor taskExecutor)
    {
        this.taskExecutor = taskExecutor;
    }

    /**
     * add the task and try to execute the next task.
     */
    public void enqueue(Task task)
    {
        this.queue.offer(task);
        task.setTaskQueue(this);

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
            taskExecutor.execute(next);
        }
        else
        {
            this.isRunning.set(false);
            //double check
            next = this.queue.peek();
            if (next != null && this.isRunning.compareAndSet(false, true))
            {
                taskExecutor.execute(next);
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
