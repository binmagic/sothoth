package sothoth.ocean.repository.test;

import com.google.common.collect.Lists;
import sothoth.ocean.repository.OptInvocation;
import sothoth.ocean.repository.handler.BatchDeleteInvocation;
import sothoth.ocean.repository.handler.BulkSaveInvocation;
import sothoth.ocean.repository.handler.CountInvocation;
import sothoth.ocean.repository.handler.CountResult;
import sothoth.ocean.repository.handler.DeleteInvocation;
import sothoth.ocean.repository.handler.FuzzySearchInvocation;
import sothoth.ocean.repository.handler.FuzzySearchResult;
import sothoth.ocean.repository.handler.GetInvocation;
import sothoth.ocean.repository.handler.GetResult;
import sothoth.ocean.repository.handler.HandlerContainer;
import sothoth.ocean.repository.handler.HashInvocation;
import sothoth.ocean.repository.handler.InsertCommitInvocation;
import sothoth.ocean.repository.handler.InsertIndexInvocation;
import sothoth.ocean.repository.handler.InsertInvocation;
import sothoth.ocean.repository.handler.InsertResult;
import sothoth.ocean.repository.handler.ListInvocation;
import sothoth.ocean.repository.handler.ListResult;
import sothoth.ocean.repository.handler.MGetInvocation;
import sothoth.ocean.repository.handler.MGetResult;
import sothoth.ocean.repository.handler.RepositoryHandler;
import sothoth.ocean.repository.handler.Result;
import sothoth.ocean.repository.handler.SAddInvocation;
import sothoth.ocean.repository.handler.SampleCountResult;
import sothoth.ocean.repository.handler.SampleGetInvocation;
import sothoth.ocean.repository.handler.SampleGetResult;
import sothoth.ocean.repository.handler.SampleListResult;
import sothoth.ocean.repository.handler.SaveInvocation;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RedisHandler implements RepositoryHandler
{
    private RedisTemplate template;
    private EntityMapper mapper;

    public RedisHandler(RedisTemplate template, EntityMapper mapper)
    {
        this.template = template;
        this.mapper = mapper;
    }

    public RedisData convert2RedisData(String keySpace, byte[] data)
    {
        return null;
    }

    private RedisData convert2RedisData(SaveInvocation invocation)
    {
        Object entity = invocation.getEntity();
        if (entity instanceof RedisData)
        {
            return (RedisData)entity;
        }

        RedisData redisData = new RedisData();
        redisData.init(invocation.getId(), entity);
        return redisData;
    }

    private RedisData convert2RedisData(GetInvocation invocation)
    {
        RedisData redisData = new RedisData();
        redisData.init(invocation.getId(), null);
        return redisData;
    }

    private RedisData convert2RedisData(DeleteInvocation invocation)
    {
        RedisData redisData = new RedisData();
        redisData.init(invocation.getId(), null);
        return redisData;
    }

    @Override
    public void save(HandlerContainer container, SaveInvocation invocation)
    {
        container.fireSave(invocation);

        RedisData redisData = convert2RedisData(invocation);
        template.invalidKey(redisData.getId());
    }

    @Override
    public void bulkSave(HandlerContainer container, BulkSaveInvocation invocation)
    {
        container.fireBulkSave(invocation);
    }

    @Override
    public InsertResult insert(HandlerContainer container, InsertInvocation invocation)
    {
        return container.fireInsert(invocation);
    }

    @Override
    public void insertCommit(HandlerContainer container, InsertCommitInvocation invocation)
    {
        container.fireInsertCommit(invocation);
    }

    @Override
    public InsertResult insertIndex(HandlerContainer container, InsertIndexInvocation invocation)
    {
        return container.fireInsertIndex(invocation);
    }

    @Override
    public GetResult get(HandlerContainer container, GetInvocation invocation)
    {
        RedisData redisData = convert2RedisData(invocation);
        if (template.exists(redisData.getId()))
        {
            Map<byte[], byte[]> map = template.hmget(redisData.getId());
            Object entity = mapper.fromHash(map);
            if (entity != null)
            {
                return new SampleGetResult(entity);
            }
        }

        GetResult result = container.fireGet(invocation);
        if (result == null)
        {
            return null;
        }

        Object entity = result.getEntity();
        if (entity == null)
        {
            return null;
        }

        Map<byte[], byte[]> hash = mapper.toHash(entity);
        template.hmset(redisData.getId(), hash);
        template.ttl(redisData.getId(), redisData.getTtl());
        return result;
    }

    @Override
    public MGetResult mGet(HandlerContainer container, MGetInvocation invocation)
    {
        return container.fireMGet(invocation);
    }

    @Override
    public void delete(HandlerContainer container, DeleteInvocation invocation)
    {
        container.fireDelete(invocation);

        RedisData redisData = convert2RedisData(invocation);
        template.invalidKey(redisData.getId());
    }

    @Override
    public void batchDelete(HandlerContainer container, BatchDeleteInvocation invocation)
    {
        container.fireBatchDelete(invocation);
    }

    @Override
    public CountResult count(HandlerContainer container, CountInvocation invocation)
    {
        long count = template.scard(resolveKeySpace(invocation.getJavaType()));
        return new SampleCountResult(count);
    }

    private String resolveKeySpace(Class<?> javaType)
    {
        return javaType.getCanonicalName();
    }

    @Override
    public ListResult list(HandlerContainer container, ListInvocation invocation)
    {
        List<Object> list = getAllOf(container, invocation.getJavaType(), invocation.getOffset(), invocation.getRows());
        return new SampleListResult(list);
    }

    private <T> List<T> getAllOf(HandlerContainer container, Class<?> entityType, long offset, int rows)
    {
        Set<String> ids = template.sMember(resolveKeySpace(entityType));
        List<String> keys = Lists.newArrayList(ids);
        if (keys.isEmpty() || keys.size() < offset)
        {
            return Collections.emptyList();
        }

        offset = Math.max(0, offset);
        if (rows > 0)
        {
            keys = keys.subList((int)offset, Math.min((int)offset + rows, keys.size()));
        }

        List<T> result = Lists.newArrayListWithCapacity(keys.size());
        for (String key : keys)
        {
            RedisData redisData = convert2RedisData(key, null);
            Object entity = get(container, new SampleGetInvocation(redisData.getRawId(), entityType));
            result.add((T)entity);
        }
        return result;
    }

    @Override
    public Result operate(HandlerContainer container, OptInvocation invocation)
    {
        if (invocation instanceof HashInvocation || invocation instanceof SAddInvocation)
        {
            throw new UnsupportedOperationException("unsupported operation!");
        }

        return container.invokeOperate(invocation);
    }

    @Override
    public FuzzySearchResult fuzzySearch(HandlerContainer container, FuzzySearchInvocation invocation)
    {
        return container.invokeFuzzySearch(invocation);
    }
}
