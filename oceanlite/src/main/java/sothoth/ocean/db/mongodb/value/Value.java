package sothoth.ocean.db.mongodb.value;

import lombok.Getter;
import lombok.Setter;
import sothoth.ocean.db.mongodb.ValueMap;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
public class Value<K, V> implements ValueMap
{
    private K oceanReKey;
    private V value;

    public Value()
    {
    }

    public Value(K oceanReKey, V value)
    {
        this.oceanReKey = oceanReKey;
        this.value = value;
    }

    @Override
    public Map<String, Object> toValueMap()
    {
        Map<String, Object> map = new HashMap<>();
        map.put("value", value);
        map.put("oceanReKey", oceanReKey);
        return map;
    }
}
