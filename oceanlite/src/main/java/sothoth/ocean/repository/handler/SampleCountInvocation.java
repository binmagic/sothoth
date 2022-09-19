package sothoth.ocean.repository.handler;

public class SampleCountInvocation implements CountInvocation
{
    private Class<?> javaType;

    public SampleCountInvocation(Class<?> javaType)
    {
        this.javaType = javaType;
    }

    @Override
    public Class<?> getJavaType()
    {
        return javaType;
    }

    public void setJavaType(Class<?> javaType)
    {
        this.javaType = javaType;
    }
}
