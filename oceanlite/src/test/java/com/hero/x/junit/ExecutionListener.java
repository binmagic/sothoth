package com.hero.x.junit;

import java.util.ArrayList;
import java.util.List;

import org.junit.runner.Description;
import org.junit.runner.Result;
import org.junit.runner.notification.Failure;
import org.junit.runner.notification.RunListener;

public class ExecutionListener extends RunListener
{
    private JunitResultRecorder recorder = new JunitResultRecorder();
    private MethodInfo methodInfo;
    private List<MethodInfo> methodInfoList = new ArrayList<>();

    public void testRunStarted(Description description)
    {
        System.out.println("--------- START ----------");
        recorder = new JunitResultRecorder();
    }

    public void testRunFinished(Result result) throws Exception
    {
        recorder.setSuccessful(result.wasSuccessful());
        recorder.setMethodInfoList(methodInfoList);
        System.out.println("--------- END ----------");
        System.out.println("执行结果 : " + result.wasSuccessful());
        System.out.println("执行时间 : " + result.getRunTime());
        System.out.println("执行数量 : " + result.getRunCount());
        System.out.println("失败数量 : " + result.getFailureCount());
        System.out.println("忽略数量 : " + result.getIgnoreCount());
        //        Failure failure= result.getFailures().get(1);
    }

    public JunitResultRecorder getRecorder()
    {
        return recorder;
    }
}