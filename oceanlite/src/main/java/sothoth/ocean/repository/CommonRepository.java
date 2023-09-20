package sothoth.ocean.repository;

public interface CommonRepository extends Repository<Object, Object>
{
    void init(RepositoryInvoker invoker, EntityMeta entityMeta);

    EntityMeta getEntityMeta();
}
