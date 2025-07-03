package sothoth.ocean.repository.handler;

public class SampleFuzzySaerchInvocation implements FuzzySearchInvocation
{
    private Class<?> javaType;
    private String fieldName;
    private String query;
    private int start;
    private int end;

    public SampleFuzzySaerchInvocation(Class<?> javaType, String fieldName, String query, int start, int end)
    {
        this.javaType = javaType;
        this.fieldName = fieldName;
        this.query = query;
        this.start = start;
        this.end = end;
    }

    @Override
    public Class<?> getJavaType()
    {
        return javaType;
    }

    @Override
    public String getFieldName()
    {
        return fieldName;
    }

    @Override
    public String getQuery()
    {
        return query;
    }

    @Override
    public int getStart()
    {
        return start;
    }

    @Override
    public int getEnd()
    {
        return end;
    }
}
