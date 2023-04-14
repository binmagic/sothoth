package sothoth.ocean.db.meta;

import meta.common.io.Octets;

import java.util.ArrayList;
import java.util.List;

final class ListVariable extends AbstractVariable<List<Object>>
{
    private Variable valueType;

    ListVariable()
    {
        value = new ArrayList<Object>();
    }

    ListVariable(Variable valueType)
    {
        this.valueType = valueType;
        value = new ArrayList<Object>();
    }

    @Override
    public Octets marshal(Octets oc)
    {
        oc.push(value.size());
        for (Object v : value)
        {
            valueType.setValue(v);
            valueType.marshal(oc);
        }
        return oc;
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        value.clear();
        int size = oc.popInt();
        for (int i = 0; i < size; ++i)
        {
            Variable v = valueType.dupclicate();
            v.unmarshal(oc);
            value.add(v.getValue());
        }
        return oc;
    }

    @Override
    public boolean isSameType(Variable other)
    {
        if (getClass() != other.getClass())
        {
            return false;
        }

        ListVariable otherVariable = (ListVariable)other;
        return valueType.isSameType(otherVariable.valueType);
    }

    @Override
    public boolean compatible(Variable otherVariable)
    {
        if (getClass() != otherVariable.getClass())
        {
            return false;
        }

        ListVariable other = (ListVariable)otherVariable;
        return valueType.compatible(other.valueType);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setValue(Object obj)
    {
        List<Object> list = (List<Object>)obj;
        value.clear();
        value.addAll(list);
    }

    @Override
    public void assignTo(Variable other)
    {
        if (other.getClass() != getClass())
        {
            throw new RuntimeException("can not assign list to " + other.getClass().getCanonicalName());
        }

        ListVariable otherList = (ListVariable)other;
        otherList.value.clear();
        for (Object obj : value)
        {
            valueType.setValue(obj);
            Variable v = otherList.valueType.dupclicate();
            valueType.assignTo(v);
            otherList.value.add(v.getValue());
        }
    }

    @Override
    public Variable dupclicate()
    {
        return new ListVariable(valueType.dupclicate());
    }
}
