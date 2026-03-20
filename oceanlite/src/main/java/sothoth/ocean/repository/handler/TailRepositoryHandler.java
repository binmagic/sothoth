package sothoth.ocean.repository.handler;

import sothoth.ocean.repository.OptInvocation;

import java.util.HashSet;

public class TailRepositoryHandler implements RepositoryHandler
{
    //    private CommonRepository repository;
    //
    //    @Override
    //    public void setRepository(CommonRepository repository)
    //    {
    //        this.repository = repository;
    //    }

    @Override
    public boolean canPersistEntity(Class<?> entityType)
    {
        return false;
    }

    @Override
    public void save(HandlerContainer container, SaveInvocation invocation)
    {

    }

    @Override
    public void bulkSave(HandlerContainer container, BulkSaveInvocation invocation)
    {

    }

    @Override
    public InsertResult insert(HandlerContainer container, InsertInvocation invocation)
    {
        return null;
    }

    @Override
    public void insertCommit(HandlerContainer container, InsertCommitInvocation invocation)
    {

    }

    @Override
    public InsertResult insertIndex(HandlerContainer container, InsertIndexInvocation invocation)
    {
        return null;
    }

    @Override
    public GetResult get(HandlerContainer container, GetInvocation invocation)
    {
        //        EntityMeta entityMeta = this.repository.getEntityMeta();
        //        if (entityMeta.isStrictMode())
        //        {
        //            return Validators.unsupport("unsupport get method for type %s", entityMeta.getJavaType());
        //        }
        return null;
    }

    @Override
    public void delete(HandlerContainer container, DeleteInvocation invocation)
    {

    }

    @Override
    public void batchDelete(HandlerContainer container, BatchDeleteInvocation invocation)
    {

    }

    @Override
    public CountResult count(HandlerContainer container, CountInvocation invocation)
    {
        //        EntityMeta entityMeta = this.repository.getEntityMeta();
        //        if (entityMeta.isStrictMode())
        //        {
        //            return Validators.unsupport("unsupport count method for type %s", entityMeta.getJavaType());
        //        }
        return null;
    }

    @Override
    public ListResult list(HandlerContainer container, ListInvocation invocation)
    {
        //        EntityMeta entityMeta = this.repository.getEntityMeta();
        //        if (entityMeta.isStrictMode())
        //        {
        //            return Validators.unsupport("unsupport list method for type %s", entityMeta.getJavaType());
        //        }
        return null;
    }

    @Override
    public Result operate(HandlerContainer container, OptInvocation invocation)
    {
        //        EntityMeta entityMeta = this.repository.getEntityMeta();
        //        if (invocation instanceof QueryOptInvocation && entityMeta.isStrictMode())
        //        {
        //            return Validators.unsupport("unsupport list method for type %s", entityMeta.getJavaType());
        //        }
        return null;
    }

    @Override
    public FuzzySearchResult fuzzySearch(HandlerContainer container, FuzzySearchInvocation invocation)
    {
        return new SampleFuzzySearchResult(new HashSet<>());
    }
}
