package concurrent;

import java.util.concurrent.TimeUnit;

public interface ScheduleExecutor extends Shutdown
{
    void schedule(Runnable task, long delay, TimeUnit unit);

    default void schedule(Runnable task, long delay)
    {
        schedule(task, delay, TimeUnit.MILLISECONDS);
    }

    void scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit);

    default void scheduleAtFixedRate(Runnable task, long initialDelay, long period)
    {
        scheduleAtFixedRate(task, initialDelay, period, TimeUnit.MILLISECONDS);
    }
}
