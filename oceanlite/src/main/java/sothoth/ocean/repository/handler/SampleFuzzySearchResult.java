package sothoth.ocean.repository.handler;

import java.util.Set;

public class SampleFuzzySearchResult implements FuzzySearchResult
{
    private Set<String> values;

    public SampleFuzzySearchResult(Set<String> values)
    {
        this.values = values;
    }

    @Override
    public Set<String> getValues()
    {
        return values;
    }
}
