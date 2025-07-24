package sothoth.ocean.repository.handler;

import meta.common.util.Pair;

import java.util.List;

public interface BulkSaveInvocation extends Invocation
{
    /**
     * pair(id, entity)
     */
    List<Pair<Object, Object>> pairList();
}
