package sothoth.ocean.repository;

import meta.common.util.debug.Validators;
import sothoth.ocean.repository.handler.CountResult;
import sothoth.ocean.repository.handler.GetResult;
import sothoth.ocean.repository.handler.InsertResult;
import sothoth.ocean.repository.handler.ListResult;
import sothoth.ocean.repository.handler.MGetResult;
import sothoth.ocean.repository.handler.SampleBatchDeleteInvocation;
import sothoth.ocean.repository.handler.SampleBulkSaveInvocation;
import sothoth.ocean.repository.handler.SampleCountInvocation;
import sothoth.ocean.repository.handler.SampleDeleteInvocation;
import sothoth.ocean.repository.handler.SampleDropTableInvocation;
import sothoth.ocean.repository.handler.SampleFuzzySaerchInvocation;
import sothoth.ocean.repository.handler.SampleGetInvocation;
import sothoth.ocean.repository.handler.SampleInsertCommitInvocation;
import sothoth.ocean.repository.handler.SampleInsertIndexInvocation;
import sothoth.ocean.repository.handler.SampleInsertInvocation;
import sothoth.ocean.repository.handler.SampleListInvocation;
import sothoth.ocean.repository.handler.SampleMGetInvocation;
import sothoth.ocean.repository.handler.SampleSaveInvocation;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SampleRepository implements CommonRepository
{
    private EntityMeta entityMeta;
    private RepositoryInvoker invoker;

    public SampleRepository()
    {
    }

    @Override
    public void init(RepositoryInvoker invoker, EntityMeta entityMeta)
    {
        this.invoker = Validators.requireNotNull(invoker, "repository invoker is null");
        this.entityMeta = Validators.requireNotNull(entityMeta, "entity meta is null!");
    }

    @Override
    public EntityMeta getEntityMeta()
    {
        return entityMeta;
    }

    public RepositoryInvoker getInvoker()
    {
        return invoker;
    }

    @Override
    public EntityMeta getMeta()
    {
        return entityMeta;
    }

    @Override
    public void save(Object o, Object entity)
    {
        this.invoker.save(new SampleSaveInvocation(o, entity, entityMeta.getJavaType()));
    }

    @Override
    public void save(Object o, PartialUpdate<Object> partialUpdate)
    {
        this.invoker.save(new SampleSaveInvocation(o, partialUpdate, entityMeta.getJavaType()));
    }

    @Override
    public void bulkSave(Map<Object, Object> map)
    {
        this.invoker.bulkSave(new SampleBulkSaveInvocation(entityMeta.getJavaType(), map));
    }

    @Override
    public long insert(Object entity)
    {
        InsertResult result = this.invoker.insert(new SampleInsertInvocation(entityMeta.getJavaType(), entity));
        if (result == null)
        {
            return -1L;
        }
        return result.getKey();
    }

    @Override
    public void insertCommit(long index, Object entity)
    {
        this.invoker.insertCommit(new SampleInsertCommitInvocation(entityMeta.getJavaType(), index, entity));
    }

    @Override
    public long insertIndex()
    {
        InsertResult result = this.invoker.insertIndex(new SampleInsertIndexInvocation(entityMeta.getJavaType()));
        if (result == null)
        {
            return -1L;
        }
        return result.getKey();
    }

    @Override
    public Object get(Object o)
    {
        GetResult result = this.invoker.get(new SampleGetInvocation(o, entityMeta.getJavaType()));
        if (result == null)
        {
            return null;
        }
        return result.getEntity();
    }

    @Override
    public Object getAndVersionCheck(Object o)
    {
        GetResult result = this.invoker.get(new SampleGetInvocation(o, entityMeta.getJavaType()));
        if (result == null)
        {
            return null;
        }
        return result.getEntity();
    }

    @Override
    public Map<Object, Object> mGet(List<Object> ids)
    {
        MGetResult result = this.invoker.mGet(new SampleMGetInvocation(ids, entityMeta.getJavaType()));
        if (result == null)
        {
            return Collections.emptyMap();
        }
        return result.getEntity();
    }

    @Override
    public void delete(Object o)
    {
        this.invoker.delete(new SampleDeleteInvocation(o, entityMeta.getJavaType()));
    }

    public void batchDelete(List<Object> ids)
    {
        this.invoker.batchDelete(new SampleBatchDeleteInvocation(ids, entityMeta.getJavaType()));
    }

    @Override
    public long count()
    {
        CountResult result = this.invoker.count(new SampleCountInvocation(entityMeta.getJavaType()));
        if (result == null)
        {
            return 0;
        }
        return result.getCount();
    }

    @Override
    public Iterable<Object> list()
    {
        ListResult result = this.invoker.list(new SampleListInvocation(entityMeta.getJavaType(), 0, -1));
        if (result == null)
        {
            return Collections.emptyList();
        }
        return result.result();
    }

    @Override
    public void dropTable()
    {
        this.invoker.dropTable(new SampleDropTableInvocation(entityMeta.getJavaType()));
    }

    @Override
    public Set<String> fuzzySearch(String fieldName, String query, int start, int end)
    {
        return this.invoker.fuzzySearch(new SampleFuzzySaerchInvocation(
            entityMeta.getJavaType(), fieldName, query, start, end)).getValues();
    }
}
