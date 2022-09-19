package sothoth.ocean.repository;

public interface CollectionRepository<ID, T> extends Repository<ID, T>
{
    void offer(T entity);

    T pop();
}
