package concurrent;

import org.apache.log4j.Logger;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class CommonScheduleExecutor implements ScheduleExecutor
{
    @SuppressWarnings("checkstyle:ConstantName")
    private static final Logger logger = Logger.getLogger("ocean");
    /**
     * 执行定时任务的线程池，用来接收处理外界传入的不特定任务。 Ocean类自身没有给它添加任务，所以它应该可以剥离出去。 线程数量至少是3个
     */
    private ScheduledExecutorService scheduledExecutor;

    public void init(int threadNum, String threadPrefix)
    {
        scheduledExecutor = Executors.newScheduledThreadPool(threadNum, new DefaultThreadFactory(threadPrefix));
    }

    @Override
    public void schedule(Runnable task, long delay, TimeUnit unit)
    {
        scheduledExecutor.schedule(task, delay, unit);
    }

    @Override
    public void scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit)
    {
        scheduledExecutor.scheduleAtFixedRate(task, initialDelay, period, unit);
    }

    @Override
    public void shutdown() throws InterruptedException
    {
        scheduledExecutor.shutdown();
        if (scheduledExecutor.awaitTermination(1, TimeUnit.SECONDS))
        {
            logger.info("shutdown scheduled executor success");
        }
    }
}
