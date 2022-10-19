package com.hero.x.junit;

import org.junit.runner.JUnitCore;

public class Execute
{
    public static void run(Class<?> clazz)
    {
        JUnitCore runner = new JUnitCore();
        ExecutionListener listener = new ExecutionListener();
        runner.addListener(listener);
        runner.run(clazz);
        System.out.println(listener.getRecorder());
    }

    public static void batchRun(Class<?>... classes)
    {
        JUnitCore runner = new JUnitCore();
        ExecutionListener listener = new ExecutionListener();
        runner.addListener(listener);
        for (Class<?> clazz : classes)
        {
            runner.run(clazz);
            System.out.println(listener.getRecorder());
        }
    }
}
