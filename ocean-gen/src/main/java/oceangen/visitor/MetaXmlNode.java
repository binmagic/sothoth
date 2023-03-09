package oceangen.visitor;

import oceangen.types.Bean;
import oceangen.types.Type;
import oceangen.types.TypeAny;
import oceangen.types.TypeBool;
import oceangen.types.TypeByte;
import oceangen.types.TypeEnum;
import oceangen.types.TypeFloat;
import oceangen.types.TypeInt;
import oceangen.types.TypeList;
import oceangen.types.TypeLong;
import oceangen.types.TypeMap;
import oceangen.types.TypeOctets;
import oceangen.types.TypeSet;
import oceangen.types.TypeShort;
import oceangen.types.TypeString;

import org.w3c.dom.Element;

public class MetaXmlNode implements Visitor
{
    private Element element;

    public MetaXmlNode(Element element)
    {
        this.element = element;
    }

    @Override
    public void visit(TypeInt type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeFloat type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeBool type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeString type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeOctets type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeList type)
    {
        element.setAttribute("type", type.getName());
        element.setAttribute("value", type.getValueType().getName());
    }

    @Override
    public void visit(TypeSet type)
    {
        element.setAttribute("type", type.getName());
        element.setAttribute("value", type.getValueType().getName());
    }

    @Override
    public void visit(TypeMap type)
    {
        element.setAttribute("type", type.getName());
        element.setAttribute("key", type.getKeyType().getName());
        element.setAttribute("value", type.getValueType().getName());
    }

    @Override
    public void visit(Bean type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeEnum type)
    {
    }

    @Override
    public void visit(TypeByte type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeShort type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeLong type)
    {
        visitBasic(type);
    }

    @Override
    public void visit(TypeAny type)
    {
    }

    private void visitBasic(Type type)
    {
        element.setAttribute("type", type.getName());
    }
}
