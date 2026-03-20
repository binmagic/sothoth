package sothoth.ocean.repository.handler;

import sothoth.ocean.repository.OptInvocation;
import sothoth.ocean.repository.SampleHandlerPipeline;

import java.util.HashSet;

public class HandlerContainer
{
    private final String name;
    private RepositoryHandler handler;
    private final SampleHandlerPipeline pipeline;

    private HandlerContainer prev;
    private HandlerContainer next;

    public HandlerContainer(String name, RepositoryHandler handler, SampleHandlerPipeline pipeline)
    {
        this.name = name;
        this.handler = handler;
        this.pipeline = pipeline;
    }

    public void setHandler(RepositoryHandler handler)
    {
        this.handler = handler;
    }

    public RepositoryHandler getHandler()
    {
        return handler;
    }

    public SampleHandlerPipeline getPipeline()
    {
        return pipeline;
    }

    public String getName()
    {
        return name;
    }

    public HandlerContainer getPrev()
    {
        return prev;
    }

    public void setPrev(HandlerContainer prev)
    {
        this.prev = prev;
    }

    public HandlerContainer getNext()
    {
        return next;
    }

    public void setNext(HandlerContainer next)
    {
        this.next = next;
    }

    public HandlerContainer findNext()
    {
        return next;
    }

    public HandlerContainer findPrev()
    {
        return prev;
    }

    public void fireSave(SaveInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return;
        }

        container.invokeSave(invocation);
    }

    public void invokeSave(SaveInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            fireSave(invocation);
            return;
        }

        repositoryHandler.save(this, invocation);
    }

    public void fireBulkSave(BulkSaveInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return;
        }
        container.invokeBulkSave(invocation);
    }

    public void invokeBulkSave(BulkSaveInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            fireBulkSave(invocation);
            return;
        }
        repositoryHandler.bulkSave(this, invocation);
    }

    public GetResult fireGet(GetInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return null;
        }

        return container.invokeGet(invocation);
    }

    public GetResult invokeGet(GetInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            return fireGet(invocation);
        }

        return repositoryHandler.get(this, invocation);
    }

    public MGetResult fireMGet(MGetInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return null;
        }

        return container.invokeMGet(invocation);
    }

    public MGetResult invokeMGet(MGetInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            return fireMGet(invocation);
        }

        return repositoryHandler.mGet(this, invocation);
    }

    public void fireBatchDelete(BatchDeleteInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return;
        }

        container.invokeBatchDelete(invocation);
    }

    public void invokeBatchDelete(BatchDeleteInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            fireBatchDelete(invocation);
            return;
        }

        repositoryHandler.batchDelete(this, invocation);
    }

    public void fireDelete(DeleteInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return;
        }

        container.invokeDelete(invocation);
    }

    public void invokeDelete(DeleteInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            fireDelete(invocation);
            return;
        }

        repositoryHandler.delete(this, invocation);
    }

    public CountResult fireCount(CountInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return null;
        }

        return container.invokeCount(invocation);
    }

    public CountResult invokeCount(CountInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            return fireCount(invocation);
        }

        return repositoryHandler.count(this, invocation);
    }

    public ListResult fireList(ListInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return null;
        }

        return container.invokeList(invocation);
    }

    public ListResult invokeList(ListInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            return fireList(invocation);
        }

        return repositoryHandler.list(this, invocation);
    }

    public Result fireOperate(OptInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return null;
        }

        return container.invokeOperate(invocation);
    }

    public Result invokeOperate(OptInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            return fireOperate(invocation);
        }

        return repositoryHandler.operate(this, invocation);
    }

    public void fireDropTable(DropTableInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return;
        }

        container.invokeDropTable(invocation);
    }

    public void invokeDropTable(DropTableInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            fireDropTable(invocation);
            return;
        }

        repositoryHandler.dropTable(this, invocation);
    }

    public InsertResult invokeInsert(InsertInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            return fireInsert(invocation);
        }

        return repositoryHandler.insert(this, invocation);
    }

    public InsertResult fireInsert(InsertInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return null;
        }

        return container.invokeInsert(invocation);
    }

    public InsertResult invokeInsertIndex(InsertIndexInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            return fireInsertIndex(invocation);
        }

        return repositoryHandler.insertIndex(this, invocation);
    }

    public InsertResult fireInsertIndex(InsertIndexInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return null;
        }
        return container.invokeInsertIndex(invocation);
    }

    public void invokeInsertCommit(InsertCommitInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            fireInsertCommit(invocation);
            return;
        }

        repositoryHandler.insertCommit(this, invocation);
    }

    public void fireInsertCommit(InsertCommitInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return;
        }
        container.invokeInsertCommit(invocation);
    }

    public FuzzySearchResult invokeFuzzySearch(FuzzySearchInvocation invocation)
    {
        RepositoryHandler repositoryHandler = this.handler;
        if (repositoryHandler == null)
        {
            return fireFuzzySearch(invocation);
        }

        return repositoryHandler.fuzzySearch(this, invocation);
    }

    public FuzzySearchResult fireFuzzySearch(FuzzySearchInvocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return new SampleFuzzySearchResult(new HashSet<>());
        }
        return container.invokeFuzzySearch(invocation);
    }
}
