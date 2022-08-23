package concurrent;

import org.apache.log4j.Logger;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * 使用自定义线程池进行网络消息转发。
 */
class AsyncTaskService implements RunnableExecutor
{
    @SuppressWarnings("checkstyle:ConstantName")
    private static final Logger logger = Logger.getLogger("ocean");

    private ExecutorService taskExecutor;

    public void init(int threadNum, String threadPrefix)
    {
        taskExecutor = Executors.newFixedThreadPool(threadNum, new DefaultThreadFactory(threadPrefix));
    }

    @Override
    public void execute(final Runnable task)
    {
        taskExecutor.execute(task);
    }

    @Override
    public void shutdown() throws InterruptedException
    {
        taskExecutor.shutdown();
        if (taskExecutor.awaitTermination(1, TimeUnit.SECONDS))
        {
            logger.info("shutdown procedure executor success");
        }
    }
}
