package sothoth.ocean.repository.handler;

public class SampleGetResult implements GetResult
{
    private Object entity;

    public SampleGetResult(Object entity)
    {
        this.entity = entity;
    }

    @Override
    public Object getEntity()
    {
        return this.entity;
    }
}
