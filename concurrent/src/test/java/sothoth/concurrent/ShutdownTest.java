package sothoth.concurrent;

import org.junit.Assert;
import org.junit.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ShutdownTest
{
    /**
     * 当异步执行器被关闭，内部的线程池也会被关闭
     */
    @Test
    public void testShutdownAsyncActuator() throws InterruptedException
    {
        ExecutorService executor = Executors.newFixedThreadPool(20);
        AsyncActuator asyncActuator = new AsyncActuator();
        asyncActuator.init(200, 3, executor);
        asyncActuator.shutdown();

        Assert.assertTrue(executor.isShutdown());
    }
}
