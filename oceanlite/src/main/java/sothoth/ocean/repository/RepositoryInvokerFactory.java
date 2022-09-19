package sothoth.ocean.repository;

import meta.common.util.debug.Validators;
import sothoth.ocean.repository.handler.RepositoryHandler;
import sothoth.ocean.repository.handler.RepositoryHandlerFactory;

public class RepositoryInvokerFactory
{
    public static RepositoryInvoker getInvoker(Configuration configuration)
    {
        SampleHandlerPipeline pipeline = new SampleHandlerPipeline();
        for (Configuration.PipelineEntry entry : configuration.pipelineEntries())
        {
            String name = Validators.requireNotEmpty(entry.getName());
            RepositoryHandlerFactory factory = entry.getHandlerFactory();
            RepositoryHandler handler = Validators.requireNotNull(factory.getHandler());
            pipeline.addLast(name, handler);
        }

        return new PipelineRepositoryInvoker(pipeline);
    }
}
