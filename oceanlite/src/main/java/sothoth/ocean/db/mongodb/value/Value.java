package sothoth.ocean.db.mongodb.value;

import sothoth.ocean.db.mongodb.ValueMap;

import java.util.HashMap;
import java.util.Map;

public class Value<K, V> implements ValueMap
{
    private K id;
    private V value;

    public Value()
    {
    }

    public Value(K id, V value)
    {
        this.id = id;
        this.value = value;
    }

    @Override
    public Map<String, Object> toValueMap()
    {
        Map<String, Object> map = new HashMap<>();
        map.put("value", value);
        map.put("tableKey__", id);
        return map;
    }

    public K getId()
    {
        return id;
    }

    public void setId(K id)
    {
        this.id = id;
    }

    public V getValue()
    {
        return value;
    }

    public void setValue(V value)
    {
        this.value = value;
    }
}
