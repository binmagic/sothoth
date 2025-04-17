package sothoth.ocean.repository.handler;

public class SampleDropTableInvocation implements DropTableInvocation
{
    private Class<?> javaType;

    public SampleDropTableInvocation(Class<?> javaType)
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
