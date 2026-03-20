package sothoth.ocean.repository;

import meta.common.util.ObjectUtils;
import meta.common.util.debug.Validators;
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
import sothoth.ocean.repository.handler.HandlerContainer;
import sothoth.ocean.repository.handler.HeadRepositoryHandler;
import sothoth.ocean.repository.handler.InsertCommitInvocation;
import sothoth.ocean.repository.handler.InsertIndexInvocation;
import sothoth.ocean.repository.handler.InsertInvocation;
import sothoth.ocean.repository.handler.InsertResult;
import sothoth.ocean.repository.handler.ListInvocation;
import sothoth.ocean.repository.handler.ListResult;
import sothoth.ocean.repository.handler.MGetInvocation;
import sothoth.ocean.repository.handler.MGetResult;
import sothoth.ocean.repository.handler.RepositoryHandler;
import sothoth.ocean.repository.handler.Result;
import sothoth.ocean.repository.handler.SaveInvocation;
import sothoth.ocean.repository.handler.TailRepositoryHandler;

/**
 * 多层的仓库，根据分层实现不同仓库的多层缓存
 */
public class SampleHandlerPipeline implements HandlerPipeline
{
    private final HandlerContainer head;
    private final HandlerContainer tail;

    public SampleHandlerPipeline()
    {
        this.head = new HandlerContainer("head", new HeadRepositoryHandler(), this);
        this.tail = new HandlerContainer("tail", new TailRepositoryHandler(), this);
        this.head.setNext(this.tail);
        this.tail.setPrev(this.head);
    }

    @Override
    public void addLast(String name, RepositoryHandler handler)
    {
        if (Validators.isEmpty(name))
        {
            name = "";
        }
        else
        {
            HandlerContainer container = doFindHolderAfter(this.head, name);
            if (container != null)
            {
                throw new RuntimeException("duplicate repository handler " + name);
            }
        }

        doAddBefore(this.tail, new HandlerContainer(name, handler, this));
    }

    @Override
    public void addFirst(String name, RepositoryHandler handler)
    {
        if (Validators.isEmpty(name))
        {
            name = "";
        }
        else
        {
            HandlerContainer container = doFindHolderAfter(this.head, name);
            if (container != null)
            {
                throw new RuntimeException("duplicate repository handler " + name);
            }
        }

        doAddAfter(this.head, new HandlerContainer(name, handler, this));
    }

    @Override
    public boolean remove(String name)
    {
        if (Validators.isEmpty(name))
        {
            name = "";
        }

        boolean removed = false;
        HandlerContainer next = this.head;
        while (true)
        {
            if (ObjectUtils.nullSafeEquals(name, next.getName()))
            {
                HandlerContainer target = next;
                next = next.getNext();
                doRemove(target);
                removed = true;
            }
            else
            {
                next = next.getNext();
            }

            if (next == null || next == this.tail)
            {
                break;
            }
        }
        return removed;
    }

    private static void doRemove(HandlerContainer container)
    {
        HandlerContainer prev = container.getPrev();
        HandlerContainer next = container.getNext();
        prev.setNext(next);
        next.setPrev(prev);
    }

    private static void doAddAfter(HandlerContainer container, HandlerContainer add)
    {
        HandlerContainer next = container.getNext();

        container.setNext(add);
        add.setPrev(container);

        add.setNext(next);
        next.setPrev(add);
    }

    private static void doAddBefore(HandlerContainer container, HandlerContainer add)
    {
        HandlerContainer prev = container.getPrev();

        prev.setNext(add);
        add.setPrev(prev);

        add.setNext(container);
        container.setPrev(add);
    }

    private static void doReplace(HandlerContainer container, HandlerContainer newContainer)
    {
        HandlerContainer prev = container.getPrev();
        HandlerContainer next = container.getNext();

        newContainer.setPrev(prev);
        newContainer.setNext(next);

        prev.setNext(newContainer);
        next.setPrev(newContainer);
    }

    private static HandlerContainer doFindHolderAfter(HandlerContainer container, String name)
    {
        HandlerContainer next = container;
        do
        {
            if (ObjectUtils.nullSafeEquals(name, next.getName()))
            {
                return next;
            }
            next = next.getNext();
        } while (next != null);
        return null;
    }

    public HandlerContainer getHead()
    {
        return head;
    }

    public HandlerContainer getTail()
    {
        return tail;
    }

    @Override
    public void save(SaveInvocation invocation)
    {
        this.head.invokeSave(invocation);
    }

    @Override
    public void bulkSave(BulkSaveInvocation invocation)
    {
        this.head.invokeBulkSave(invocation);
    }

    @Override
    public InsertResult insert(InsertInvocation invocation)
    {
        return this.head.invokeInsert(invocation);
    }

    @Override
    public void insertCommit(InsertCommitInvocation invocation)
    {
        this.head.invokeInsertCommit(invocation);
    }

    @Override
    public InsertResult insertIndex(InsertIndexInvocation invocation)
    {
        return this.head.invokeInsertIndex(invocation);
    }

    @Override
    public GetResult get(GetInvocation invocation)
    {
        return this.head.invokeGet(invocation);
    }

    @Override
    public MGetResult mGet(MGetInvocation invocation)
    {
        return this.head.invokeMGet(invocation);
    }

    @Override
    public void delete(DeleteInvocation invocation)
    {
        this.head.invokeDelete(invocation);
    }

    @Override
    public void batchDelete(BatchDeleteInvocation invocation)
    {
        this.head.invokeBatchDelete(invocation);
    }

    @Override
    public CountResult count(CountInvocation invocation)
    {
        return this.head.invokeCount(invocation);
    }

    @Override
    public ListResult list(ListInvocation invocation)
    {
        return this.head.invokeList(invocation);
    }

    @Override
    public Result operate(OptInvocation invocation)
    {
        return this.head.invokeOperate(invocation);
    }

    @Override
    public void dropTable(DropTableInvocation invocation)
    {
        this.head.invokeDropTable(invocation);
    }

    @Override
    public FuzzySearchResult fuzzySearch(FuzzySearchInvocation invocation)
    {
        return this.head.invokeFuzzySearch(invocation);
    }
}
