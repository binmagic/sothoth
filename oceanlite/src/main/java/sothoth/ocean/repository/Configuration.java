package sothoth.ocean.repository;

import sothoth.ocean.repository.handler.RepositoryHandlerFactory;

import java.util.List;

public interface Configuration
{
    List<PipelineEntry> pipelineEntries();

    interface PipelineEntry
    {
        String getName();

        RepositoryHandlerFactory getHandlerFactory();
    }
}
