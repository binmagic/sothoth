package sothoth.ocean.repository.handler;

public class SampleInsertInvocation implements InsertInvocation
{
    private final Class<?> javaType;
    private final Object entity;

    public SampleInsertInvocation(Class<?> javaType, Object entity)
    {
        this.javaType = javaType;
        this.entity = entity;
    }

    @Override
    public Class<?> getJavaType()
    {
        return javaType;
    }

    @Override
    public Object getEntity()
    {
        return entity;
    }
}
