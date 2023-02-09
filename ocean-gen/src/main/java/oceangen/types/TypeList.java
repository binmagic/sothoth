package oceangen.types;

import oceangen.visitor.Visitor;

public class TypeList extends TypeCollection
{
    public TypeList()
    {
    }

    public TypeList(String value)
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
        return "list";
    }

    @Override
    public Type prepare(String keyType, String valueType)
    {
        if (keyType != null && keyType.length() > 0)
        {
            throw new RuntimeException(getName() + " type does not need a key");
        }

        return new TypeList(valueType);
    }
}
