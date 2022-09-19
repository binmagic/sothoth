package sothoth.ocean.repository.test;

import java.util.Map;

public interface EntityMapper
{
    Map<byte[], byte[]> toHash(Object entity);

    Object fromHash(Map<byte[], byte[]> hash);
}
