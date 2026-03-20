package sothoth.ocean.repository.handler;

import java.util.List;

public class SampleBatchDeleteInvocation implements BatchDeleteInvocation
{
    private List<Object> ids;
    private Class<?> javaType;

    public SampleBatchDeleteInvocation(List<Object> ids, Class<?> javaType)
    {
        this.ids = ids;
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

    @Override
    public List<Object> getIds()
    {
        return ids;
    }

    public void setIds(List<Object> ids)
    {
        this.ids = ids;
    }
}
