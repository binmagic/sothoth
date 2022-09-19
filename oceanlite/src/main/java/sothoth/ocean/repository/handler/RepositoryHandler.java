package sothoth.ocean.repository.handler;

public interface RepositoryHandler
{
    void save(HandlerContainer container, SaveInvocation invocation);

    GetResult get(HandlerContainer container, GetInvocation invocation);

    void delete(HandlerContainer container, DeleteInvocation invocation);

    CountResult count(HandlerContainer container, CountInvocation invocation);

    ListResult list(HandlerContainer container, ListInvocation invocation);

    Result operate(HandlerContainer container, Invocation invocation);
}
