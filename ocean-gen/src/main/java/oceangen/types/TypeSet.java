package oceangen.types;

import oceangen.visitor.Visitor;

public class TypeSet extends TypeCollection
{
    public TypeSet()
    {
    }

    public TypeSet(String value)
    {
        super(value);
    }

    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
    }

    @Override
    public String getName()
    {
        return "set";
    }

    @Override
    public Type prepare(String keyType, String valueType)
    {
        if (keyType != null && keyType.length() > 0)
        {
            throw new RuntimeException(getName() + " type does not need a key");
        }

        return new TypeSet(valueType);
    }
}
