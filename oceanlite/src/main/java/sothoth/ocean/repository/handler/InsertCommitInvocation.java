package sothoth.ocean.repository.handler;

public interface InsertCommitInvocation extends Invocation
{
    long getIndex();

    Object getEntity();
}
