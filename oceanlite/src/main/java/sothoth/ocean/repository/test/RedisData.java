package sothoth.ocean.repository.test;

import java.util.HashMap;
import java.util.Map;

public class RedisData
{
    private String id;
    private Map<byte[], byte[]> properties = new HashMap<>();
    private long ttl;

    public void init(Object id, Object entity)
    {
    }

    public String getId()
    {
        return id;
    }

    public void setId(String id)
    {
        this.id = id;
    }

    public Map<byte[], byte[]> getProperties()
    {
        return properties;
    }

    public void setProperties(Map<byte[], byte[]> properties)
    {
        this.properties = properties;
    }

    public long getTtl()
    {
        return ttl;
    }

    public void setTtl(long ttl)
    {
        this.ttl = ttl;
    }

    public Object getRawId()
    {
        return null;
    }

    public Object getRawEntity()
    {
        return null;
    }
}
