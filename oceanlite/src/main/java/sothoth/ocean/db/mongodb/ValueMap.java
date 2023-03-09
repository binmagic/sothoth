package sothoth.ocean.db.mongodb;

import java.util.Map;

/**
 * 定义这个接口是为了方便地导出对象有哪些属性，以及它们的值
 */
public interface ValueMap
{
    Map<String, Object> toValueMap();
}
