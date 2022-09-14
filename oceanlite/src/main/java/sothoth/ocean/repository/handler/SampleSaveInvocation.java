package sothoth.ocean.repository.handler;

public class SampleSaveInvocation implements SaveInvocation
{
    private Object id;
    private Object entity;
    private Class<?> javaType;

    public SampleSaveInvocation(Object id, Object entity, Class<?> javaType)
    {
        this.id = id;
        this.entity = entity;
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
