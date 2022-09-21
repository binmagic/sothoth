package sothoth.ocean.repository.handler;

public interface RepositoryHandler
{
    void save(HandlerContainer container, SaveInvocation invocation);

    /**
     * 查询
     *
     * @param container
     * @param invocation
     * @return null 没有能够处理的handler
     */
    GetResult get(HandlerContainer container, GetInvocation invocation);

    /**
     * 删除
     *
     * @param container
     * @param invocation
     */
    void delete(HandlerContainer container, DeleteInvocation invocation);

    /**
     * 获取数量
     *
     * @param container
     * @param invocation
     * @return null 没有能够处理的handler
     */
    CountResult count(HandlerContainer container, CountInvocation invocation);

    /**
     * 获取列表
     *
     * @param container
     * @param invocation
     * @return null 没有能够处理的handler
     */
    ListResult list(HandlerContainer container, ListInvocation invocation);

    /**
     * 特殊操作
     *
     * @param container
     * @param invocation
     * @return null 没有能够处理的handler
     */
    Result operate(HandlerContainer container, Invocation invocation);
}
