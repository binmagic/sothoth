package sothoth.concurrent;

import org.apache.log4j.Logger;

public abstract class Task implements Runnable
{
    private static final Logger LOGGER = Logger.getLogger("sothoth/concurrent");

    public final String key;
    private TaskQueue taskQueue;
    // private long createTime;
    // private long startTime;
    // private long endTime;

    public Task(String key)
    {
        this.key = key;
        // createTime = System.currentTimeMillis();
    }

    @Override
    public final void run()
    {
        // startTime = System.currentTimeMillis();
        try
        {
            if (runable())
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
            if (taskQueue != null)
            {
                taskQueue.dequeue();
            }
        }
    }

    protected boolean runable()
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
}
