package sothoth.ocean.repository;

public class SampleEntityMeta implements EntityMeta
{
    private Class<?> idType;
    private Class<?> javaType;
    private boolean strictMode = false;

    public SampleEntityMeta(Class<?> idType, Class<?> javaType)
    {
        this.idType = idType;
        this.javaType = javaType;
    }

    @Override
    public Class<?> getIdType()
    {
        return idType;
    }

    public void setIdType(Class<?> idType)
    {
        this.idType = idType;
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
    public boolean isStrictMode()
    {
        return strictMode;
    }

    public SampleEntityMeta setStrictMode(boolean strictMode)
    {
        this.strictMode = strictMode;
        return this;
    }
}
