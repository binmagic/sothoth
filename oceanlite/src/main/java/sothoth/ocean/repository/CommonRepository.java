package sothoth.ocean.repository;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface CommonRepository extends Repository<Object, Object>
{
    void init(RepositoryInvoker invoker, EntityMeta entityMeta);

    EntityMeta getEntityMeta();

    CommonRepository EMPTY = new CommonRepository()
    {
        @Override
        public void init(RepositoryInvoker invoker, EntityMeta entityMeta)
        {

        }

        @Override
        public EntityMeta getEntityMeta()
        {
            return null;
        }

        @Override
        public EntityMeta getMeta()
        {
            return null;
        }

        @Override
        public void save(Object id, Object entity)
        {

        }

        @Override
        public void save(Object id, PartialUpdate<Object> partialUpdate)
        {

        }

        @Override
        public void bulkSave(Map<Object, Object> map)
        {

        }

        @Override
        public long insert(Object entity)
        {
            return 0;
        }

        @Override
        public void insertCommit(long index, Object entity)
        {

        }

        @Override
        public long insertIndex()
        {
            return 0;
        }

        @Override
        public Object get(Object id)
        {
            return null;
        }

        @Override
        public Object getAndVersionCheck(Object id)
        {
            return null;
        }

        @Override
        public Map<Object, Object> mGet(List<Object> ids)
        {
            return Collections.emptyMap();
        }

        @Override
        public void delete(Object id)
        {

        }

        @Override
        public void batchDelete(List<Object> ids)
        {

        }

        @Override
        public long count()
        {
            return 0;
        }

        @Override
        public Iterable<Object> list()
        {
            return null;
        }

        @Override
        public void dropTable()
        {

        }

        @Override
        public Set<String> fuzzySearch(String fieldName, String query, int start, int end)
        {
            return new HashSet<>();
        }
    };
}
