package oceangen.types;

import oceangen.Utils;

import oceangen.visitor.TypeName;
import org.w3c.dom.Element;

public class Variable
{
    protected String name;
    protected String type;
    protected String keyType;
    protected String valueType;
    protected String descrition;

    protected Type variableType;
    protected boolean id;

    public Variable(String name, String type, boolean id)
    {
        this.name = name;
        this.type = type;
        this.id = id;
    }

    public Variable(Element element)
    {
        this.name = Utils.makeStrStartWithLowerCase(element.getAttribute("name").trim());
        this.type = element.getAttribute("type").trim();
        this.keyType = element.getAttribute("key").trim();
        this.valueType = element.getAttribute("value").trim();

        verifyName();
    }

    public String getName()
    {
        return this.name;
    }

    public String typeName()
    {
        return this.type;
    }

    public Type getType()
    {
        return this.variableType;
    }

    public final String getValueType()
    {
        return valueType;
    }

    public final String getKeyType()
    {
        return keyType;
    }

    public boolean isId()
    {
        return id;
    }

    public String getTypeAndName()
    {
        return TypeName.get(getType()) + " " + getName();
    }

    public void prepare(boolean any)
    {
        if (any)
        {
            try
            {
                this.variableType = Type.get(this.type, this.keyType, this.valueType);
            }
            catch (Exception e)
            {
                this.variableType = new TypeAny(this.type);
            }
        }
        else
        {
            this.variableType = Type.get(this.type, this.keyType, this.valueType);
        }
    }

    private void verifyName()
    {
        if (!Utils.checkName(this.name))
        {
            throw new RuntimeException("variable name : " + this.name + " is reserverd");
        }
    }
}
