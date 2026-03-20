package sothoth.ocean.repository;

import sothoth.ocean.repository.handler.BatchDeleteInvocation;
import sothoth.ocean.repository.handler.BulkSaveInvocation;
import sothoth.ocean.repository.handler.CountInvocation;
import sothoth.ocean.repository.handler.CountResult;
import sothoth.ocean.repository.handler.DeleteInvocation;
import sothoth.ocean.repository.handler.DropTableInvocation;
import sothoth.ocean.repository.handler.FuzzySearchInvocation;
import sothoth.ocean.repository.handler.FuzzySearchResult;
import sothoth.ocean.repository.handler.GetInvocation;
import sothoth.ocean.repository.handler.GetResult;
import sothoth.ocean.repository.handler.InsertCommitInvocation;
import sothoth.ocean.repository.handler.InsertIndexInvocation;
import sothoth.ocean.repository.handler.InsertInvocation;
import sothoth.ocean.repository.handler.InsertResult;
import sothoth.ocean.repository.handler.ListInvocation;
import sothoth.ocean.repository.handler.ListResult;
import sothoth.ocean.repository.handler.MGetInvocation;
import sothoth.ocean.repository.handler.MGetResult;
import sothoth.ocean.repository.handler.Result;
import sothoth.ocean.repository.handler.SaveInvocation;

/**
 * 多层的仓库，根据分层实现不同仓库的多层缓存
 */
public class PipelineRepositoryInvoker implements RepositoryInvoker
{
    private SampleHandlerPipeline pipeline;

    public PipelineRepositoryInvoker(SampleHandlerPipeline pipeline)
    {
        this.pipeline = pipeline;
    }

    @Override
    public void save(SaveInvocation invocation)
    {
        this.pipeline.save(invocation);
    }

    @Override
    public void bulkSave(BulkSaveInvocation invocation)
    {
        this.pipeline.bulkSave(invocation);
    }

    @Override
    public InsertResult insert(InsertInvocation invocation)
    {
        return this.pipeline.insert(invocation);
    }

    @Override
    public void insertCommit(InsertCommitInvocation invocation)
    {
        this.pipeline.insertCommit(invocation);
    }

    @Override
    public InsertResult insertIndex(InsertIndexInvocation invocation)
    {
        return this.pipeline.insertIndex(invocation);
    }

    @Override
    public GetResult get(GetInvocation invocation)
    {
        return this.pipeline.get(invocation);
    }

    @Override
    public MGetResult mGet(MGetInvocation invocation)
    {
        return this.pipeline.mGet(invocation);
    }

    @Override
    public void delete(DeleteInvocation invocation)
    {
        this.pipeline.delete(invocation);
    }

    @Override
    public void batchDelete(BatchDeleteInvocation invocation)
    {
        this.pipeline.batchDelete(invocation);
    }

    @Override
    public CountResult count(CountInvocation invocation)
    {
        return this.pipeline.count(invocation);
    }

    @Override
    public ListResult list(ListInvocation invocation)
    {
        return this.pipeline.list(invocation);
    }

    @Override
    public Result operate(OptInvocation invocation)
    {
        return this.pipeline.operate(invocation);
    }

    @Override
    public void dropTable(DropTableInvocation invocation)
    {
        this.pipeline.dropTable(invocation);
    }

    @Override
    public FuzzySearchResult fuzzySearch(FuzzySearchInvocation invocation)
    {
        return this.pipeline.fuzzySearch(invocation);
    }
}
