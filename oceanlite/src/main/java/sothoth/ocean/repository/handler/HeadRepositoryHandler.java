package sothoth.ocean.repository.handler;

import sothoth.ocean.repository.OptInvocation;

public class HeadRepositoryHandler implements RepositoryHandler
{
    @Override
    public boolean canPersistEntity(Class<?> entityType)
    {
        return false;
    }

    @Override
    public void save(HandlerContainer container, SaveInvocation invocation)
    {
        container.fireSave(invocation);
    }

    @Override
    public void bulkSave(HandlerContainer container, BulkSaveInvocation invocation)
    {
        container.fireBulkSave(invocation);
    }

    @Override
    public InsertResult insert(HandlerContainer container, InsertInvocation invocation)
    {
        return container.fireInsert(invocation);
    }

    @Override
    public void insertCommit(HandlerContainer container, InsertCommitInvocation invocation)
    {
        container.fireInsertCommit(invocation);
    }

    @Override
    public InsertResult insertIndex(HandlerContainer container, InsertIndexInvocation invocation)
    {
        return container.fireInsertIndex(invocation);
    }

    @Override
    public GetResult get(HandlerContainer container, GetInvocation invocation)
    {
        return container.fireGet(invocation);
    }

    @Override
    public void delete(HandlerContainer container, DeleteInvocation invocation)
    {
        container.fireDelete(invocation);
    }

    @Override
    public void batchDelete(HandlerContainer container, BatchDeleteInvocation invocation)
    {
        container.fireBatchDelete(invocation);
    }

    @Override
    public CountResult count(HandlerContainer container, CountInvocation invocation)
    {
        return container.fireCount(invocation);
    }

    @Override
    public ListResult list(HandlerContainer container, ListInvocation invocation)
    {
        return container.fireList(invocation);
    }

    @Override
    public Result operate(HandlerContainer container, OptInvocation invocation)
    {
        return container.fireOperate(invocation);
    }

    @Override
    public FuzzySearchResult fuzzySearch(HandlerContainer container, FuzzySearchInvocation invocation)
    {
        return container.fireFuzzySearch(invocation);
    }
}
