package sothoth.ocean.repository.handler;

public class SampleInsertResult implements InsertResult
{
    private long key;

    public SampleInsertResult(long key)
    {
        this.key = key;
    }

    @Override
    public long getKey()
    {
        return this.key;
    }
}
