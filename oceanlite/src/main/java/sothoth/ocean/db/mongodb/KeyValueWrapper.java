package sothoth.ocean.db.mongodb;

import sothoth.ocean.base.Bean;
import sothoth.ocean.base.Utils;

import java.util.HashMap;
import java.util.Map;

/**
 * 定义这个接口是为了方便地导出对象有哪些属性，以及它们的值
 */
@SuppressWarnings("checkstyle:ClassTypeParameterName")
public class KeyValueWrapper<K1, K2, V> extends Bean implements ValueMap
{
    public K1 k1;
    public K2 k2;
    public V value;

    @SuppressWarnings("checkstyle:MemberName")
    @org.bson.codecs.pojo.annotations.BsonProperty("_id")
    public String tableKey__;

    public KeyValueWrapper(K1 k1, K2 k2, V value)
    {
        tableKey__ = Utils.combineKeys(k1, k2);
        this.k1 = k1;
        this.k2 = k2;
        this.value = value;
    }

    KeyValueWrapper()
    {

    }

    @Override
    public Map<String, Object> toValueMap()
    {
        Map<String, Object> map = new HashMap<>();
        map.put("firstKeys", k1);
        map.put("secondKeys", k2);
        map.put("tableKey__", Utils.combineKeys(k1, k2));
        map.put("value", value);
        return map;
    }
}
