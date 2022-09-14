package sothoth.ocean.repository.handler;

import sothoth.ocean.repository.SampleHandlerPipeline;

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
        RepositoryHandler handler = this.handler;
        if (handler == null)
        {
            fireSave(invocation);
            return;
        }

        handler.save(this, invocation);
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
        RepositoryHandler handler = this.handler;
        if (handler == null)
        {
            return fireGet(invocation);
        }

        return handler.get(this, invocation);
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
        RepositoryHandler handler = this.handler;
        if (handler == null)
        {
            fireDelete(invocation);
            return;
        }

        handler.delete(this, invocation);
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
        RepositoryHandler handler = this.handler;
        if (handler == null)
        {
            return fireCount(invocation);
        }

        return handler.count(this, invocation);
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
        RepositoryHandler handler = this.handler;
        if (handler == null)
        {
            return fireList(invocation);
        }

        return handler.list(this, invocation);
    }

    public Result fireOperate(Invocation invocation)
    {
        HandlerContainer container = findNext();
        if (container == null)
        {
            return null;
        }

        return container.invokeOperate(invocation);
    }

    public Result invokeOperate(Invocation invocation)
    {
        RepositoryHandler handler = this.handler;
        if (handler == null)
        {
            return fireOperate(invocation);
        }

        return handler.operate(this, invocation);
    }
}
