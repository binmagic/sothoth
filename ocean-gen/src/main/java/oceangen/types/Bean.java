package oceangen.types;

import oceangen.Utils;
import oceangen.visitor.MetaXmlNode;
import oceangen.visitor.Visitor;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.LinkedHashMap;
import java.util.Map;

public class Bean extends Type
{
    protected String name;
    protected String description;
    protected boolean any = false;
    protected Map<String, Variable> variables = new LinkedHashMap<>();
    protected Map<String, Integer> enums = new LinkedHashMap<>();
    protected String use;

    protected Bean()
    {
    }

    public String getUse()
    {
        return use;
    }

    public Bean(Element root, String use)
    {
        try
        {
            this.name = root.getAttribute("name");
            this.use = use;
            if (!Utils.checkName(this.name))
            {
                throw new RuntimeException("bean name : " + this.name + " is reserved");
            }

            if (root.hasAttribute("any"))
            {
                any = Boolean.valueOf(root.getAttribute("any"));
            }

            NodeList children = root.getChildNodes();
            for (int i = 0; i < children.getLength(); ++i)
            {
                Node node = children.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE)
                {
                    continue;
                }

                Element element = (Element)node;
                if ("variable".equalsIgnoreCase(node.getNodeName()))
                {
                    Variable variable = new Variable(element);

                    if (variable.getName().equals("tableKey__"))
                    {
                        throw new RuntimeException("\"tableKey__\" is a reserved var name, do not use it!");
                    }

                    if (variable.getName().equals("lastUpdateTime__"))
                    {
                        throw new RuntimeException("\"lastUpdateTime__\" is a reserved var name, do not use it!");
                    }

                    if (this.variables.put(variable.getName(), variable) != null)
                    {
                        throw new RuntimeException("duplicate variable name : " + variable.getName() + " in bean " + this.name);
                    }

                    char firstChar = variable.getName().charAt(0);
                    if (!(firstChar >= 'a' && firstChar <= 'z'))
                    {
                        throw new RuntimeException("variable name : " + variable.getName() + " in bean " + this.name + " should begin with a English letter");
                    }
                    if (any && !Type.existType(variable.getValueType()))
                    {
                        Type.add(new TypeAny(variable.getValueType()));
                    }
                }
                else if ("enum".equalsIgnoreCase(node.getNodeName()))
                {
                    if (this.enums.put(element.getAttribute("name"), Integer.valueOf(element.getAttribute("value"))) != null)
                    {
                        throw new RuntimeException("duplicate enum name : " + element.getAttribute("name") + " in bean " + this.name);
                    }
                }

            }
        }
        catch (Exception e)
        {
            e.printStackTrace();
            throw new RuntimeException("parse " + this.name + " failed");
        }

        Type.add(this);
    }

    public Map<String, Variable> getVariables()
    {
        return this.variables;
    }

    public Map<String, Integer> getEnums()
    {
        return this.enums;
    }

    public String getTypeName()
    {
        return this.name;
    }

    public boolean isAny()
    {
        return any;
    }

    @Override
    public String getName()
    {
        return this.name;
    }

    @Override
    public void accept(Visitor visitor)
    {
        visitor.visit(this);
    }

    @Override
    public boolean isBasicType()
    {
        return false;
    }

    @Override
    public boolean isBean()
    {
        return true;
    }

    public void prepare()
    {
        for (Map.Entry<String, Variable> entry : getVariables().entrySet())
        {
            try
            {
                entry.getValue().prepare(this.any);
            }
            catch (Exception e)
            {
                System.out.println("parse variable  " + entry.getKey() + " of " + this.name + " failed");
                e.printStackTrace();
            }
        }
    }

    public void check()
    {
    }

    public final void genMetaXml(Document doc, Element root)
    {
        Element element = doc.createElement("bean");
        element.setAttribute("name", getName());
        for (Variable v : variables.values())
        {
            Element vNode = doc.createElement("variable");
            vNode.setAttribute("name", v.getName());
            v.getType().accept(new MetaXmlNode(vNode));
            element.appendChild(vNode);
        }
        root.appendChild(element);
    }
}
