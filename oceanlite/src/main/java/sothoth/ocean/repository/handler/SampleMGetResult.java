package sothoth.ocean.repository.handler;

import java.util.Map;

public class SampleMGetResult implements MGetResult
{
    private Map<Object, Object> values;

    public SampleMGetResult(Map<Object, Object> values)
    {
        this.values = values;
    }

    @Override
    public Map<Object, Object> getEntity()
    {
        return values;
    }
}
