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
 * 在pipeline之前多添加一层执行器，以备以后如果有不同想法可以在这里做一下修改
 */
public interface RepositoryInvoker
{
    void save(SaveInvocation invocation);

    void bulkSave(BulkSaveInvocation invocation);

    InsertResult insert(InsertInvocation invocation);

    void insertCommit(InsertCommitInvocation insertCommitInvocation);

    InsertResult insertIndex(InsertIndexInvocation invocation);

    GetResult get(GetInvocation invocation);

    MGetResult mGet(MGetInvocation invocation);

    void delete(DeleteInvocation invocation);

    void batchDelete(BatchDeleteInvocation invocation);

    CountResult count(CountInvocation invocation);

    ListResult list(ListInvocation invocation);

    Result operate(OptInvocation invocation);

    void dropTable(DropTableInvocation invocation);

    FuzzySearchResult fuzzySearch(FuzzySearchInvocation invocation);
}
