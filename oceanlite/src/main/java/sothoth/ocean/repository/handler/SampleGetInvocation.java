package sothoth.ocean.repository.handler;

public class SampleGetInvocation implements GetInvocation
{
    private Object id;
    private Class<?> javaType;

    public SampleGetInvocation(Object id, Class<?> javaType)
    {
        this.id = id;
        this.javaType = javaType;
    }

    @Override
    public Object getId()
    {
        return id;
    }

    public void setId(Object id)
    {
        this.id = id;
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
