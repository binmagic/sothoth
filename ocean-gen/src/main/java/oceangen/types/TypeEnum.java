package oceangen.types;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import oceangen.Utils;
import oceangen.visitor.Visitor;

public class TypeEnum extends Type
{
    private String name;
    private String type;
    private Map<String, String> cases = new LinkedHashMap<String, String>();
    private Map<String, String> str2value = new HashMap<String, String>();
    private Type valueType;

    public TypeEnum(Element element)
    {
        try
        {
            this.name = element.getAttribute("name");
            this.type = element.getAttribute("type");

            NodeList children = element.getChildNodes();
            for (int i = 0; i < children.getLength(); ++i)
            {
                Node node = children.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE)
                {
                    continue;
                }

                if (!"case".equalsIgnoreCase(node.getNodeName()))
                {
                    continue;
                }

                Element caseElement = (Element)node;
                String caseName = caseElement.getAttribute("name");
                if (caseName.isEmpty())
                {
                    throw new RuntimeException("case MUST have a name");
                }
                String caseValue = caseElement.getAttribute("value");
                if (caseValue.isEmpty())
                {
                    throw new RuntimeException("case MUST have a value");
                }
                String caseStr = caseElement.getAttribute("str");
                if (caseStr.isEmpty())
                {
                    throw new RuntimeException("case MUST have a str");
                }

                if (this.cases.containsKey(caseName))
                {
                    throw new RuntimeException("duplicate case name : " + caseName + " in enum " + this.name);
                }

                if (this.cases.containsValue(caseValue))
                {
                    throw new RuntimeException("duplicate case value : " + caseName + " in enum " + this.name);
                }

                if (this.str2value.containsKey(caseStr))
                {
                    throw new RuntimeException("duplicate case str : " + caseStr + " in enum " + this.name);
                }

                this.cases.put(caseName, caseValue);
                this.str2value.put(caseStr, caseValue);
            }

            this.valueType = Type.get(this.type, null, null);
            if (this.valueType == null || !this.valueType.isBasicType())
            {
                throw new RuntimeException("type of enum MUST be basic type");
            }
        }
        catch (Exception e)
        {
            e.printStackTrace();
            throw new RuntimeException("parse " + this.name + " failed");
        }

        Type.add(this);
    }

    public String getSimpleClassName()
    {
        return Utils.getSimpleName(this.name);
    }

    public String getPackageName()
    {
        return Utils.getPackageName(this.name);
    }

    public Type getValueType()
    {
        return this.valueType;
    }

    @Override
    public boolean isBasicType()
    {
        return this.valueType.isBasicType();
    }

    @Override
    public String getName()
    {
        return this.name;
    }

    public void prepare()
    {
    }

    public Map<String, String> getAllCases()
    {
        return this.cases;
    }

    public boolean haveValue(String value)
    {
        return this.cases.containsValue(value);
    }

    public boolean haveStr(String str)
    {
        return this.str2value.containsKey(str);
    }

    public String getValue(String str)
    {
        return this.str2value.get(str);
    }

    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
    }
}
