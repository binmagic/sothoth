package sothoth.ocean.repository.handler;

import java.util.Set;

public interface FuzzySearchResult extends Result
{
    Set<String> getValues();
}
