package sothoth.ocean.repository.test;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

public class RedisTemplate
{
    public void invalidKey(String id)
    {

    }

    public void hset(String id, String key, Object value)
    {

    }

    public boolean exists(String id)
    {
        return true;
    }

    public Map<byte[], byte[]> hmget(String id)
    {
        return Collections.emptyMap();
    }

    public void hmset(String id, Map<byte[], byte[]> hash)
    {
    }

    public void ttl(String id, long ttl)
    {

    }

    public long scard(String key)
    {
        return 0L;
    }

    public Set<String> sMember(String key)
    {
        return Collections.emptySet();
    }
}
