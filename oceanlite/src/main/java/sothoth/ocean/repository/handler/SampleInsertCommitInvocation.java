package sothoth.ocean.repository.handler;

public class SampleInsertCommitInvocation implements InsertCommitInvocation
{
    private final Class<?> javaType;
    private final long index;
    private final Object entity;

    public SampleInsertCommitInvocation(Class<?> javaType, long index, Object entity)
    {
        this.javaType = javaType;
        this.index = index;
        this.entity = entity;
    }

    @Override
    public long getIndex()
    {
        return index;
    }

    @Override
    public Object getEntity()
    {
        return entity;
    }

    @Override
    public Class<?> getJavaType()
    {
        return javaType;
    }
}
