package sothoth.ocean.repository;

public interface HashRepository<K, T> extends Repository<K, T>
{
    Iterable<String> keys(K id);

    Iterable<Object> values(K id);

    Object getValue(K id, String key);

    void put(K id, String key, Object value);
}
