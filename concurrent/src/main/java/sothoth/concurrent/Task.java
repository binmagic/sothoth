package sothoth.concurrent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class Task implements Runnable
{
    private static final Logger LOGGER = LoggerFactory.getLogger("concurrent");

    private final String key;
    private volatile TaskQueue taskQueue;
    // private long createTime;
    private long startTime;
    // private long endTime;

    public Task(String key)
    {
        this.key = key;
        // createTime = System.currentTimeMillis();
    }

    @Override
    public final void run()
    {
        startTime = System.currentTimeMillis();
        try
        {
            if (runnable())
            {
                exec();
            }
            else
            {
                discard();
            }
        }
        catch (Throwable e)
        {
            LOGGER.error(e.getMessage(), e);
        }
        finally
        {
            done();
            if (taskQueue == null)
            {
                LOGGER.debug("[Task的队列引用为空][key={}][this={}]", key, this);
            }
            else
            {
                taskQueue.dequeue();
            }
        }
    }

    protected boolean runnable()
    {
        return true;
    }

    protected void discard()
    {
    }

    protected void done()
    {
        // endTime = System.currentTimeMillis();
        // logger.info("[Task:{}][wait={}][exec={}]", key, startTime - createTime, endTime - startTime);
    }

    protected abstract void exec() throws Exception;

    public void setTaskQueue(TaskQueue taskQueue)
    {
        this.taskQueue = taskQueue;
    }

    TaskQueue getTaskQueue()
    {
        return taskQueue;
    }

    public String getKey()
    {
        return key;
    }

    public long getStartTime()
    {
        return startTime;
    }
}
