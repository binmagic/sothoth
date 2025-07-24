package sothoth.ocean.repository.handler;

import java.util.Map;

public interface BulkSaveInvocation extends Invocation
{
    /**
     * map(id, value)
     */
    Map<Object, Object> map();
}
