package sothoth.ocean.repository;

public interface HashRepository<ID, T> extends Repository<ID, T>
{
    Iterable<String> keys(ID id);

    Iterable<Object> values(ID id);

    Object getValue(ID id, String key);

    void put(ID id, String key, Object value);
}
