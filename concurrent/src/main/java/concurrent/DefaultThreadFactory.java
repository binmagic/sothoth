package concurrent;

import org.apache.log4j.Logger;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

public class DefaultThreadFactory implements ThreadFactory
{
    private static final Logger LOGGER = Logger.getLogger("ocean");
    private final String prefix;
    private final AtomicInteger nextId = new AtomicInteger();

    public DefaultThreadFactory(String prefix)
    {
        this.prefix = prefix;
    }

    @Override
    public Thread newThread(Runnable r)
    {
        Thread thread = new Thread(null, r, prefix + nextId.incrementAndGet());
        if (thread.isDaemon())
        {
            thread.setDaemon(false);
        }
        if (thread.getPriority() != Thread.NORM_PRIORITY)
        {
            thread.setPriority(Thread.NORM_PRIORITY);
        }
        thread.setUncaughtExceptionHandler((t, e) -> LOGGER.error(e.getMessage(), e));
        return thread;
    }
}
