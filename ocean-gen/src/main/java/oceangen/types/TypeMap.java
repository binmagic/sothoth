package oceangen.types;

import oceangen.visitor.Visitor;

public class TypeMap extends Type
{
    private Type keyType;
    private Type valueType;

    public TypeMap()
    {
    }

    public TypeMap(String key, String value)
    {
        this.keyType = Type.get(key, null, null);
        this.valueType = Type.get(value, null, null);
        if (!this.keyType.isBasicType())
        {
            throw new RuntimeException("key of map MUST be basic type");
        }
    }

    public final Type getKeyType()
    {
        return this.keyType;
    }

    public Type getValueType()
    {
        return this.valueType;
    }

    @Override
    public boolean isBasicType()
    {
        return false;
    }

    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
    }

    @Override
    public String getName()
    {
        return "map";
    }

    @Override
    public Type prepare(String keyType, String valueType)
    {
        return new TypeMap(keyType, valueType);
    }
}
