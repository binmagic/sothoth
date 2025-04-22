package sothoth.ocean.repository;

import sothoth.ocean.repository.handler.HandlerContainer;
import sothoth.ocean.repository.handler.RepositoryHandler;

public abstract class RepositoryUtils
{
    public static boolean hasOtherRepositoryCanPersistEntity(HandlerContainer container, Class<?> entityType)
    {
        HandlerContainer current = container;
        HandlerContainer next;
        while ((next = current.findNext()) != null)
        {
            RepositoryHandler handler = next.getHandler();
            if (handler != null && handler.canPersistEntity(entityType))
            {
                return true;
            }
            current = next;
        }
        return false;
    }
}
