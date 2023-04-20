package sothoth.ocean.db.meta;

import meta.common.io.Octets;

import java.util.HashSet;
import java.util.Set;

final class SetVariable extends AbstractVariable<Set<Object>>
{
    private Variable valueType;

    SetVariable()
    {
        value = new HashSet<Object>();
    }

    SetVariable(Variable valueType)
    {
        this.valueType = valueType;
        value = new HashSet<Object>();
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

        SetVariable otherVariable = (SetVariable)other;
        return valueType.isSameType(otherVariable.valueType);
    }

    @Override
    public boolean compatible(Variable otherVariable)
    {
        if (getClass() != otherVariable.getClass())
        {
            return false;
        }

        SetVariable other = (SetVariable)otherVariable;
        return valueType.compatible(other.valueType);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setValue(Object obj)
    {
        Set<Object> set = (Set<Object>)obj;
        value.clear();
        value.addAll(set);
    }

    @Override
    public void assignTo(Variable other)
    {
        if (other.getClass() != getClass())
        {
            throw new RuntimeException("can not assign set to " + other.getClass().getCanonicalName());
        }

        SetVariable otherSet = (SetVariable)other;
        otherSet.value.clear();
        for (Object obj : value)
        {
            valueType.setValue(obj);
            Variable v = otherSet.valueType.dupclicate();
            valueType.assignTo(v);
            otherSet.value.add(v.getValue());
        }
    }

    @Override
    public Variable dupclicate()
    {
        return new SetVariable(valueType.dupclicate());
    }
}
