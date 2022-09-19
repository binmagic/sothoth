package sothoth.ocean.repository.handler;

public interface ListInvocation extends Invocation
{
    long getOffset();

    int getRows();
}
