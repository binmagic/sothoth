package sothoth.ocean.repository.handler;

public class SampleListResult implements ListResult
{
    private Iterable<Object> result;

    public SampleListResult(Iterable<Object> result)
    {
        this.result = result;
    }

    @Override
    public Iterable<Object> result()
    {
        return result;
    }
}
