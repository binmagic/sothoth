
package sothoth.ocean.repository.handler;

import sothoth.ocean.repository.OptInvocation;

public interface RepositoryHandler
{
    default boolean canPersistEntity(Class<?> entityType)
    {
        return true;
    }

    void save(HandlerContainer container, SaveInvocation invocation);

    void bulkSave(HandlerContainer container, BulkSaveInvocation invocation);

    InsertResult insert(HandlerContainer container, InsertInvocation invocation);

    void insertCommit(HandlerContainer container, InsertCommitInvocation invocation);

    InsertResult insertIndex(HandlerContainer container, InsertIndexInvocation invocation);

    /**
     * 查询
     *
     * @return null 没有能够处理的handler
     */
    GetResult get(HandlerContainer container, GetInvocation invocation);

    /**
     * 批量查询
     *
     * @return null 没有能够处理的handler
     */
    default MGetResult mGet(HandlerContainer container, MGetInvocation invocation)
    {
        return container.fireMGet(invocation);
    }

    /**
     * 删除
     *
     */
    void delete(HandlerContainer container, DeleteInvocation invocation);


    /**
     * 删除
     *
     */
    void batchDelete(HandlerContainer container, BatchDeleteInvocation invocation);

    /**
     * 获取数量
     *
     * @return null 没有能够处理的handler
     */
    CountResult count(HandlerContainer container, CountInvocation invocation);

    /**
     * 获取列表
     *
     * @return null 没有能够处理的handler
     */
    ListResult list(HandlerContainer container, ListInvocation invocation);

    /**
     * 特殊操作
     *
     * @return null 没有能够处理的handler
     */
    Result operate(HandlerContainer container, OptInvocation invocation);

    default void dropTable(HandlerContainer container, DropTableInvocation invocation)
    {
        container.fireDropTable(invocation);
    }

    FuzzySearchResult fuzzySearch(HandlerContainer container, FuzzySearchInvocation invocation);
}
