package sothoth.ocean.repository;

public interface EntityParser
{
    default EntityMeta parse(EntityMeta meta, Class<?> entityType)
    {
        return meta;
    }
}
