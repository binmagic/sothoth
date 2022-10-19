package com.hero.x.junit;

import java.util.List;

public class JunitResultRecorder
{
    private String scriptName;
    private List<MethodInfo> methodInfoList;
    private boolean successful;

    public String getScriptName()
    {
        return scriptName;
    }

    public void setScriptName(String scriptName)
    {
        this.scriptName = scriptName;
    }

    public List<MethodInfo> getMethodInfoList()
    {
        return methodInfoList;
    }

    public void setMethodInfoList(List<MethodInfo> methodInfoList)
    {
        this.methodInfoList = methodInfoList;
    }

    public boolean isSuccessful()
    {
        return successful;
    }

    public void setSuccessful(boolean successful)
    {
        this.successful = successful;
    }

    @Override
    public String toString()
    {
        return "MyResultRecorder [script_name=" + scriptName + ", list=" + methodInfoList + ", result=" + successful + "]";
    }
}
