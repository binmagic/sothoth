package concurrent;

public interface RunnableExecutor extends Shutdown
{
    void execute(Runnable task);
}
