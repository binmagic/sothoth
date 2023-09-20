package sothoth.ocean.repository;

public interface EntityMeta
{
    Class<?> getIdType();

    Class<?> getJavaType();

    boolean isStrictMode();
}
