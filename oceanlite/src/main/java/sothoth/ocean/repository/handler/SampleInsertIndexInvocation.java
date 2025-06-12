package sothoth.ocean.repository.handler;

public class SampleInsertIndexInvocation implements InsertIndexInvocation
{
    private final Class<?> javaType;

    public SampleInsertIndexInvocation(Class<?> javaType)
    {
        this.javaType = javaType;
    }

    @Override
    public Class<?> getJavaType()
    {
        return javaType;
    }
}
