package sothoth.ocean.repository.handler;

import meta.common.util.debug.Validators;
import sothoth.ocean.repository.CommonRepository;
import sothoth.ocean.repository.EntityMeta;
import sothoth.ocean.repository.OptInvocation;
import sothoth.ocean.repository.QueryOptInvocation;
import sothoth.ocean.repository.RepositoryAware;

public class TailRepositoryHandler implements RepositoryHandler, RepositoryAware
{
    private CommonRepository repository;

    @Override
    public void setRepository(CommonRepository repository)
    {
        this.repository = repository;
    }

    @Override
    public void save(HandlerContainer container, SaveInvocation invocation)
    {

    }

    @Override
    public GetResult get(HandlerContainer container, GetInvocation invocation)
    {
        EntityMeta entityMeta = this.repository.getEntityMeta();
        if (entityMeta.isStrictMode())
        {
            return Validators.unsupport("unsupport get method for type %s", entityMeta.getJavaType());
        }
        return null;
    }

    @Override
    public void delete(HandlerContainer container, DeleteInvocation invocation)
    {

    }

    @Override
    public CountResult count(HandlerContainer container, CountInvocation invocation)
    {
        EntityMeta entityMeta = this.repository.getEntityMeta();
        if (entityMeta.isStrictMode())
        {
            return Validators.unsupport("unsupport count method for type %s", entityMeta.getJavaType());
        }
        return null;
    }

    @Override
    public ListResult list(HandlerContainer container, ListInvocation invocation)
    {
        EntityMeta entityMeta = this.repository.getEntityMeta();
        if (entityMeta.isStrictMode())
        {
            return Validators.unsupport("unsupport list method for type %s", entityMeta.getJavaType());
        }
        return null;
    }

    @Override
    public Result operate(HandlerContainer container, OptInvocation invocation)
    {
        EntityMeta entityMeta = this.repository.getEntityMeta();
        if (invocation instanceof QueryOptInvocation && entityMeta.isStrictMode())
        {
            return Validators.unsupport("unsupport list method for type %s", entityMeta.getJavaType());
        }
        return null;
    }

}
