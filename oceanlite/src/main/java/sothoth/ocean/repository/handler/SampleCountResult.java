package sothoth.ocean.repository.handler;

public class SampleCountResult implements CountResult
{
    private long count;

    public SampleCountResult(long count)
    {
        this.count = count;
    }

    @Override
    public long getCount()
    {
        return count;
    }

    public void setCount(long count)
    {
        this.count = count;
    }
}
