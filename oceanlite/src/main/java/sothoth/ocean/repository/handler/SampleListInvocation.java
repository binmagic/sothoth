package sothoth.ocean.repository.handler;

public class SampleListInvocation implements ListInvocation
{
    private Class<?> javaType;
    private long offset;
    private int rows = -1;

    public SampleListInvocation(Class<?> javaType, long offset, int rows)
    {
        this.javaType = javaType;
        this.offset = offset;
        this.rows = rows;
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
    public long getOffset()
    {
        return offset;
    }

    public void setOffset(long offset)
    {
        this.offset = offset;
    }

    @Override
    public int getRows()
    {
        return rows;
    }

    public void setRows(int rows)
    {
        this.rows = rows;
    }
}
