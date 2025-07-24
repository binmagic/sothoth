package sothoth.ocean.repository.handler;

import meta.common.util.Pair;

import java.util.ArrayList;
import java.util.List;

public class SampleBulkSaveInvocation implements BulkSaveInvocation
{
    private final Class<?> javaType;
    private final List<Pair<Object, Object>> pairList = new ArrayList<>();

    public SampleBulkSaveInvocation(Class<?> javaType, List<Pair<Object, Object>> pairList)
    {
        this.javaType = javaType;
        this.pairList.addAll(pairList);
    }

    @Override
    public List<Pair<Object, Object>> pairList()
    {
        return pairList;
    }

    @Override
    public Class<?> getJavaType()
    {
        return javaType;
    }
}
