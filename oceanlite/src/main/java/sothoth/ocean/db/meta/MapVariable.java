package sothoth.ocean.db.meta;

import meta.common.io.Octets;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

class MapVariable extends AbstractVariable<Map<Object, Object>>
{
    private Variable keyType;
    private Variable valueType;

    MapVariable()
    {
        value = new HashMap<Object, Object>();
    }

    MapVariable(Variable keyType, Variable valueType)
    {
        this.keyType = keyType;
        this.valueType = valueType;
        value = new HashMap<Object, Object>();
    }

    @Override
    public Octets marshal(Octets oc)
    {
        oc.push(value.size());
        for (Entry<Object, Object> entry : value.entrySet())
        {
            keyType.setValue(entry.getKey());
            valueType.setValue(entry.getValue());
            keyType.marshal(oc);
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
            Variable k = keyType.dupclicate();
            Variable v = valueType.dupclicate();
            k.unmarshal(oc);
            v.unmarshal(oc);
            value.put(k.getValue(), v.getValue());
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

        MapVariable otherVariable = (MapVariable)other;
        return keyType.isSameType(otherVariable.keyType) && valueType.isSameType(otherVariable.valueType);
    }

    @Override
    public boolean compatible(Variable otherVariable)
    {
        if (getClass() != otherVariable.getClass())
        {
            return false;
        }

        MapVariable other = (MapVariable)otherVariable;
        return keyType.compatible(other.keyType) && valueType.compatible(other.valueType);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setValue(Object obj)
    {
        Map<Object, Object> map = (Map<Object, Object>)obj;
        value.clear();
        value.putAll(map);
    }

    @Override
    public void assignTo(Variable other)
    {
        if (other.getClass() != getClass())
        {
            throw new RuntimeException("can not assign set to " + other.getClass().getCanonicalName());
        }

        MapVariable otherMap = (MapVariable)other;
        otherMap.value.clear();
        for (Entry<Object, Object> entry : value.entrySet())
        {
            keyType.setValue(entry.getKey());
            valueType.setValue(entry.getValue());
            Variable dstKey = otherMap.keyType.dupclicate();
            Variable dstValue = otherMap.valueType.dupclicate();
            keyType.assignTo(dstKey);
            valueType.assignTo(dstValue);
            otherMap.value.put(dstKey.getValue(), dstValue.getValue());
        }
    }

    @Override
    public Variable dupclicate()
    {
        return new MapVariable(keyType.dupclicate(), valueType.dupclicate());
    }
}
