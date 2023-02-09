package oceangen.types;

import oceangen.visitor.Visitor;

public class TypeAny extends Type
{
    private final String name;

    public TypeAny(String name)
    {
        this.name = name;
    }

    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
    }

    @Override
    public String getName()
    {
        return name;
    }

    @Override
    public boolean isBasicType()
    {
        return true;
    }
}
