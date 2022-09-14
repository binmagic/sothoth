package sothoth.ocean.repository.handler;

import java.util.List;

public class SampleListResult implements ListResult
{
    private List<Object> result;

    public SampleListResult(List<Object> result)
    {
        this.result = result;
    }

    @Override
    public Iterable<Object> result()
    {
        return result;
    }
}
