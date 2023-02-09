package oceangen.types;

public abstract class TypeCollection extends Type
{
    protected Type valueType;

    public TypeCollection()
    {
    }

    public TypeCollection(String value)
    {
        this.valueType = Type.get(value, null, null);
    }

    @Override
    public boolean isBasicType()
    {
        return false;
    }

    public Type getValueType()
    {
        return this.valueType;
    }
}
