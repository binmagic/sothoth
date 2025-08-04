package sothoth.ocean.repository.handler;

public interface FuzzySearchInvocation extends Invocation
{
    String getFieldName();

    String getQuery();

    int getStart();

    int getEnd();
}
