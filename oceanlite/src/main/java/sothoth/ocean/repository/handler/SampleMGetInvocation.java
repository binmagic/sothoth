package sothoth.ocean.repository.handler;

import java.util.List;

public class SampleMGetInvocation implements MGetInvocation
{
    private List<Object> ids;
    private Class<?> javaType;

    public SampleMGetInvocation(List<Object> ids, Class<?> javaType)
    {
        this.ids = ids;
        this.javaType = javaType;
    }

    @Override
    public List<Object> getIds()
    {
        return ids;
    }

    public SampleMGetInvocation setIds(List<Object> ids)
    {
        this.ids = ids;
        return this;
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
