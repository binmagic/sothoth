package sothoth.ocean.db.meta;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import sothoth.common.Octets;

public class Bean implements Variable
{
    private Meta meta;
    private String typeName;
    private String name;
    private Map<String, Variable> fields = new LinkedHashMap<>();

    Bean()
    {
    }

    Bean(String typeName, Meta meta)
    {
        this.meta = meta;
        this.typeName = typeName;
    }

    @SuppressWarnings("checkstyle:HiddenField")
    void init(Element root)
    {
        NodeList nodeList = root.getChildNodes();
        for (int i = 0; i < nodeList.getLength(); ++i)
        {
            Node node = nodeList.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE)
            {
                continue;
            }

            if (!node.getNodeName().equalsIgnoreCase("variable"))
            {
                continue;
            }

            Element element = (Element)node;
            String type = element.getAttribute("type");
            String name = element.getAttribute("name");
            String key = element.getAttribute("key");
            String value = element.getAttribute("value");
            Variable v = meta.createVariable(type, false, key, value);
            v.setName(name);
            fields.put(name, v);
        }
    }

    @Override
    public boolean compatible(Variable otherVariable)
    {
        if (getClass() != otherVariable.getClass())
        {
            return false;
        }

        Bean other = (Bean)otherVariable;
        if (!typeName.equals(other.typeName))
        {
            return false;
        }

        for (Variable v : fields.values())
        {
            Variable newV = other.fields.get(v.getName());
            if (newV == null)
            {
                continue;
            }

            if (!v.compatible(newV))
            {
                return false;
            }
        }

        return true;
    }

    Variable getField(String fieldName)
    {
        return fields.get(fieldName);
    }

    public String getTypeName()
    {
        return typeName;
    }

    @SuppressWarnings("unchecked")
    public <T> T getFieldValue(String fieldName)
    {
        Variable v = fields.get(fieldName);
        return v == null ? null : (T)v.getValue();
    }

    public void setFieldValue(String fieldName, Object value)
    {
        Variable v = fields.get(fieldName);
        if (v == null)
        {
            throw new RuntimeException("wrong fieldName:" + fieldName);
        }
        v.setValue(value);
    }

    @Override
    public String getName()
    {
        return name;
    }

    @Override
    public void setName(String name)
    {
        this.name = name;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <E> E getValue()
    {
        return (E)this;
    }

    @Override
    public void setValue(Object otherValue)
    {
        if (otherValue.getClass() != getClass())
        {
            throw new RuntimeException("bean set value error");
        }

        Bean other = (Bean)otherValue;

        for (Variable v : fields.values())
        {
            Variable otherV = other.fields.get(v.getName());
            v.setValue(otherV.getValue());
        }
    }

    @Override
    public Octets marshal(Octets oc)
    {
        for (Variable v : fields.values())
        {
            v.marshal(oc);
        }
        return oc;
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        for (Variable v : fields.values())
        {
            v.unmarshal(oc);
        }
        return oc;
    }

    @Override
    public Variable dupclicate()
    {
        Bean obj = new Bean(typeName, meta);
        for (Variable v : fields.values())
        {
            Variable newVariable = v.dupclicate();
            newVariable.setName(v.getName());
            obj.fields.put(v.getName(), newVariable);
        }
        return obj;
    }

    @Override
    public boolean isSameType(Variable other)
    {
        if (getClass() != other.getClass())
        {
            return false;
        }

        Bean otherBean = (Bean)other;

        if (!typeName.equals(otherBean.typeName))
        {
            return false;
        }

        if (fields.size() != otherBean.fields.size())
        {
            return false;
        }

        Iterator<Entry<String, Variable>> selfIt = fields.entrySet().iterator();
        Iterator<Entry<String, Variable>> otherIt = otherBean.fields.entrySet().iterator();
        while (selfIt.hasNext())
        {
            Entry<String, Variable> selfEntry = selfIt.next();
            Entry<String, Variable> otherEntry = otherIt.next();
            if (!selfEntry.getKey().equals(otherEntry.getKey()) || !selfEntry.getValue().isSameType(otherEntry.getValue()))
            {
                return false;
            }
        }

        return true;
    }

    @Override
    public void assignTo(Variable other)
    {
        if (other.getClass() != getClass())
        {
            throw new RuntimeException("can not assign bean to " + other.getClass().getCanonicalName());
        }

        Bean otherBean = (Bean)other;
        for (Variable v : fields.values())
        {
            Variable otherV = otherBean.fields.get(v.getName());
            if (otherV == null)
            {
                continue;
            }

            v.assignTo(otherV);
        }
    }
}
