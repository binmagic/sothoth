package sothoth.ocean.repository.handler;

import java.util.HashMap;
import java.util.Map;

public class SampleBulkSaveInvocation implements BulkSaveInvocation
{
    private final Class<?> javaType;
    private final Map<Object, Object> map = new HashMap<>();

    public SampleBulkSaveInvocation(Class<?> javaType, Map<Object, Object> map)
    {
        this.javaType = javaType;
        this.map.putAll(map);
    }

    @Override
    public Map<Object, Object> map()
    {
        return Map.of();
    }

    @Override
    public Class<?> getJavaType()
    {
        return javaType;
    }
}
