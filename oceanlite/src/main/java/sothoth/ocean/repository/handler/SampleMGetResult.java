package sothoth.ocean.repository.handler;

import java.util.List;

public class SampleMGetResult implements MGetResult
{
    private List<Object> values;

    public SampleMGetResult(List<Object> values)
    {
        this.values = values;
    }

    @Override
    public List<Object> getEntity()
    {
        return values;
    }
}
