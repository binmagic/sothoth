package sothoth.ocean.repository.handler;

import java.util.List;

public interface BatchDeleteInvocation extends Invocation
{
    List<Object> getIds();
}
