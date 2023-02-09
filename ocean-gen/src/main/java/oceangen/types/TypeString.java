package oceangen.types;

import oceangen.visitor.Visitor;

public class TypeString extends Type
{
    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
    }

    @Override
    public boolean isBasicType()
    {
        return true;
    }

    @Override
    public String getName()
    {
        return "string";
    }
}
