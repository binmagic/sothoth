package sothoth.ocean.repository.handler;

public class SampleSaveInvocation implements SaveInvocation
{
    private Object entity;
    private Class<?> javaType;

    public SampleSaveInvocation(Object entity, Class<?> javaType)
    {
        this.entity = entity;
        this.javaType = javaType;
    }

    @Override
    public Object getEntity()
    {
        return entity;
    }

    public void setEntity(Object entity)
    {
        this.entity = entity;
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
