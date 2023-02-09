package oceangen.types;

import oceangen.visitor.Visitor;

public class TypeOctets extends Type
{
    public TypeOctets()
    {
    }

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
        return "octets";
    }
}