package com.hero.x.junit;

public class MethodInfo
{
    private String methodName;
    private boolean result;
    private String errorMsg;

    public String getMethodName()
    {
        return methodName;
    }

    public void setMethodName(String methodName)
    {
        this.methodName = methodName;
    }

    public boolean getResult()
    {
        return result;
    }

    public void setResult(boolean result)
    {
        this.result = result;
    }

    public String getErrorMsg()
    {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg)
    {
        this.errorMsg = errorMsg;
    }

    @Override
    public String toString()
    {
        return "MethodInfo [method_name=" + methodName + ", result=" + result + ", error_msg=" + errorMsg + "]";
    }
}
