package sothoth.ocean.repository;

public interface CollectionRepository<K, T> extends Repository<K, T>
{
    void offer(T entity);

    T pop();
}
