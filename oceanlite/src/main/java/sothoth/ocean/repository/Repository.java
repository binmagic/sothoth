package sothoth.ocean.repository;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 通过代理{@link RepositoryProxyFactory}将通用仓库{@link SampleRepository}包装成用户友好的泛型仓库, 用户无需了解具体实现细节; 同时也可以根据仓库具体应用场景不同，也可能需要其他不同的通用仓库类型。
 *
 * @param <K> 主键类型
 * @param <T> 持久化实体类型
 */
public interface Repository<K, T>
{
    /**
     * 获取实体meta信息
     */
    EntityMeta getMeta();

    /**
     * 保存实体
     */
    void save(K id, T entity);

    /**
     * 保存实体
     */
    void save(K id, PartialUpdate<T> partialUpdate);

    /**
     * 批量保存
     */
    void bulkSave(Map<K, T> map);

    /**
     * 插入实体
     */
    long insert(T entity);

    /**
     * 插入实体
     */
    void insertCommit(long index, T entity);

    /**
     * 插入index
     */
    long insertIndex();

    /**
     * 获取实体
     */
    T get(K id);

    /**
     * 获取实体，在事务结束会去对比版本号
     */
    T getAndVersionCheck(K id);

    default Map<K, T> mGet(K... ids)
    {
        return mGet(List.of(ids));
    }

    Map<K, T> mGet(List<K> ids);

    /**
     * 删除实体
     */
    void delete(K id);

    void batchDelete(List<K> ids);

    /**
     * 获取实体数量
     */
    long count();

    /**
     * 获取全部实体
     */
    Iterable<T> list();

    /**
     * 清空全部实体
     */
    default void dropTable()
    {

    }

    Set<String> fuzzySearch(String fieldName, String query, int start, int end);
}
