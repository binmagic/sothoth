package sothoth.ocean.db.mongodb;

import com.mongodb.bulk.BulkWriteResult;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.BulkWriteOptions;
import com.mongodb.client.model.DeleteOneModel;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.InsertManyOptions;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.UpdateOneModel;
import com.mongodb.client.model.Updates;
import com.mongodb.client.model.WriteModel;
import meta.common.util.TimeUtils;
import org.apache.commons.collections4.OrderedMapIterator;
import org.apache.commons.collections4.trie.PatriciaTrie;
import org.bson.BsonValue;
import org.bson.Document;
import org.bson.codecs.configuration.CodecProvider;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.ocean.base.Bean;
import sothoth.ocean.base.Conf;
import sothoth.ocean.base.DbState;
import sothoth.ocean.base.MongodbConfig;
import sothoth.ocean.db.Mongodb;
import sothoth.ocean.db.mongodb.value.Value;
import sothoth.ocean.db.mongodb.value.ValueTranslator;
import sothoth.ocean.tablemodel.HotspotManger;
import sothoth.ocean.tablemodel.MapChangeMerger;
import sothoth.ocean.tablemodel.OceanTable;
import sothoth.ocean.tablemodel.Table;
import sothoth.ocean.tablemodel.TableFactory;
import sothoth.ocean.tablemodel.TableManager;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static com.mongodb.MongoClientSettings.getDefaultCodecRegistry;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.gte;
import static org.bson.codecs.configuration.CodecRegistries.fromCodecs;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

/**
 * Ocean 的 MongoDB 单机落库实现，对应配置 {@code ocean.storageEngine = mongodb_standalone}。
 *
 * <p>定位：以「最短路径写库」换吞吐。只持有一个同步 {@link com.mongodb.client.MongoClient}，
 * 周期 flush 时按集合把脏数据攒成 {@code WriteModel}，再按 {@code maxWriteBatchSize} 切成若干
 * 批 {@code bulkWrite(ordered=false)} 发出。表之间、批之间都是并行（两层 parallelStream），
 * 彼此独立提交，<b>没有跨集合事务</b>。</p>
 *
 * <p>与 {@link MongodbClusterOceanDb} 的本质差异不在「单机 / 集群」，而在落库模型：
 * Cluster 把整轮 flush 放进一个 reactivestreams 事务里统一 commit/abort，并配套脏数据落盘、
 * 失败计数与超限停机；本类<b>不具备上述任何一项</b>。</p>
 *
 * <p><b>失败语义（改写关注 / 超时参数前必须知道）</b>：{@code doWriteMongodb} 对每张表单独
 * {@code catch}，异常只打一行 error 日志；{@code flushChanged} 内部另有一层 {@code catch}；
 * {@code flush} 外面还有一层。三层都不向上传递失败，也没有返回值或标志位。紧接着
 * {@code afterFlush} 无条件把 {@code tableName2WriteModel} 换成新的空 map——即这批
 * {@code WriteModel} 被直接丢弃，<b>不重试、不落盘、不通知上层</b>。
 * 因此任何会把慢写变成异常的配置（如 {@code wtimeoutMS}、{@code socketTimeoutMS}）在本实现下
 * 都会把「写得慢」转化为「静默丢一批」。</p>
 *
 * <p>本类缺少的 Cluster 侧保护，逐项对应：{@code writeDirtyDataToFile()} 脏数据落盘、
 * {@code beforeFlush()} 重启重放、{@code flushFailCount}/{@code maxFlushFailCount} 超限
 * {@code triggerStopHook()}、{@code start()} 时残留脏数据 flush 失败即拒绝启服、
 * {@code uri2}/{@code database2} 冷热分库。</p>
 *
 * <p>写关注来自连接串，本类不显式设置 {@code WriteConcern}：{@code initMongoClient} 在
 * {@code mongoClientSettings} 为空时才用 URI 建客户端，二者同时存在时 <b>URI 被忽略</b>，
 * 调参前需确认实际走哪条分支（慢日志中 {@code provenance} 为 {@code implicitDefault} 表示
 * 未由客户端显式指定）。</p>
 *
 * @see MongodbClusterOceanDb 事务化落库 + 脏数据兜底的另一实现
 */
public class MongodbStandaloneOceanDb implements Mongodb
{
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    private static final String TABLE_IDX = "tableIdx";
    /**
     * 软删除标记
     */
    private static final String SOFT_REMOVE_KEY = "_removed";
    private MongoClient mongoClient;
    private MongoDatabase database;
    private final Map<String, List<Object>> notExists = new HashMap<>();
    /**
     * key:集合名字<br> value:所有要删除文档的filterBson集合
     */
    private final Map<String, Collection<Bson>> removed = new HashMap<>();
    /**
     * key:集合名字<br> value:所有要替换的文档
     */
    private final Map<String, List<ChangedRecord>> changed = new HashMap<>();
    private Map<String, List> tableName2WriteModel = new ConcurrentHashMap<>();
    private final Map<String, Class<?>> tableClassMap = new HashMap<>();
    private int maxWriteBatchSize = 1000;
    private boolean softRemove;
    private boolean recordStatus = false;
    private HotspotManger hotspotManger;

    public void setHotspotManger(HotspotManger hotspotManger)
    {
        this.hotspotManger = hotspotManger;
    }

    @Override
    public void init(Conf conf) throws Exception
    {
        MongodbConfig mongodb = conf.getMongodb();
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).register(new MapPropertyCodecProvider()).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(fromCodecs(new OctetsCodec(), new NumberStringCodec()), getDefaultCodecRegistry(),
                fromProviders(pojoCodecProvider));
        MongoClientSettings settings = mongodb.getMongoClientSettings();

        initMongoClient(mongodb, settings, pojoCodecRegistry);

        int tmpSize = mongodb.getMaxWriteBatchSize();
        if (tmpSize > 0)
        {
            maxWriteBatchSize = tmpSize;
        }
        softRemove = mongodb.isSoftRemove();
        recordStatus = conf.isRecordStatus();
        setHotspotManger(HotspotManger.getInstance());
    }

    private void initMongoClient(MongodbConfig config, MongoClientSettings settings, CodecRegistry codecRegistry)
    {
        if (settings != null)
        {
            mongoClient = MongoClients.create(settings);
        }
        else
        {
            mongoClient = MongoClients.create(config.getUri());
        }
        database = mongoClient.getDatabase(config.getDatabase()).withCodecRegistry(codecRegistry);
    }

    @Override
    public void start(ScheduledExecutorService executorService)
    {
    }

    @Override
    public void shutdown()
    {
        mongoClient.close();
    }

    @Override
    public boolean getRecordStatus()
    {
        return recordStatus;
    }

    @Override
    public long getNextKey(int tableId)
    {
        Document document = database.getCollection(TABLE_IDX).find(eq("id", tableId)).first();
        if (document == null)
        {
            return 0;
        }
        return document.getLong("key");
    }

    @Override
    public long getNextKey(String tableName)
    {
        Document document = database.getCollection(TABLE_IDX).find(eq("id", tableName)).first();
        if (document == null)
        {
            return 0;
        }
        return document.getLong("key");
    }

    @Override
    public void setNextKey(int tableId, long flushingNextKey)
    {
        Document value = new Document().append("id", tableId).append("key", flushingNextKey);
        database.getCollection(TABLE_IDX).replaceOne(eq("id", tableId), value, new ReplaceOptions().upsert(true));
    }

    @Override
    public void setNextKey(String tableName, long flushingNextKey)
    {
        Document value = new Document().append("id", tableName).append("key", flushingNextKey);
        database.getCollection(TABLE_IDX).replaceOne(eq("id", tableName), value, new ReplaceOptions().upsert(true));
    }

    @Override
    public boolean isUnAvailable()
    {
        return false;
    }

    /**
     * 从Mongodb集合里读取所有的文档。获取的内容没有加锁，也不在缓存里，所以数据只能读不能改。如果要对数据进行修改需要使用主键重新获取数据， 比如TestMongodbTable里的数据是TestBean。如果要修改TestBean里的内容，不可以直接调用bean.setUserId(100);
     * 必须使用这样的写法：TestMongodbTable.get(bean.getId()).setUserId(100);
     *
     * @param name 集合名称
     * @param clazz 文档数据对应的类
     * @param <V> 文档的数据类型
     * @return 保存者全部文档的列表
     */
    @Override
    public <V> List<V> findAllBeanNoLock(String name, Class<V> clazz)
    {
        final long size = database.getCollection(name).countDocuments();
        final List<V> values = new ArrayList<>((int)size);
        if (ValueTranslator.isNeedTranslate(clazz))
        {
            throw new UnsupportedOperationException("应换用findAllPrimitiveNoLock()");
        }
        else
        {
            try (MongoCursor<V> cursor = database.getCollection(name, clazz).find().iterator())
            {
                while (cursor.hasNext())
                {
                    values.add(cursor.next());
                }
            }
        }
        return Collections.unmodifiableList(values);
    }

    /**
     * 从Mongodb集合里读取所有的文档。针对数据是基本类型的情况，比如字符串或整数。因为基本类型不能直接存入，必须进行内部转换
     *
     * @param name 集合名称
     * @param key 文档的主键对应的类
     * @param clazz 文档数据对应的类
     * @param <K> 文档主键的数据类型
     * @param <V> 文档内容的数据类型
     * @return 保存者全部文档和对应主键的Map
     * @see ValueTranslator
     */
    @Override
    public <K, V> Map<K, V> findAllPrimitiveNoLock(String name, Class<K> key, Class<V> clazz)
    {

        final Map<K, V> values = new HashMap<>();
        if (ValueTranslator.isNeedTranslate(clazz))
        {
            Class<? extends Value<?, ?>> valueClass = ValueTranslator.translateClass(key, clazz);
            assert valueClass != null;
            try (MongoCursor<? extends Value<?, ?>> cursor = database.getCollection(name, valueClass).find().iterator())
            {
                while (cursor.hasNext())
                {
                    Value<?, ?> value = cursor.next();
                    values.put((K)value.getId(), (V)value.getValue());
                }
            }
        }
        else
        {
            throw new UnsupportedOperationException("应换用findAllBeanNoLock()");
        }
        return Collections.unmodifiableMap(values);
    }

    /**
     * 以（keyName == key）为依据，到集合里查询记录
     * <br>
     * FIXME 这里会读到脏数据吗？防止脏读是这个类自身的责任，还是应用层的责任？
     *
     * @param name Mongodb的集合名称
     * @param keyName 查询依据的键名
     * @param key 查询依据的键值
     * @param clazz 查询结果的类
     * @param <V> 查询结果的类
     */
    @Override
    public <K, V> V find(String name, String keyName, K key, Class<V> clazz)
    {
        try
        {
            if (ValueTranslator.isNeedTranslate(clazz))
            {
                Class<? extends Value<?, ?>> valueClass = ValueTranslator.translateClass(key.getClass(), clazz);
                assert valueClass != null;
                Value<?, ?> value = null;
                if (!softRemove)
                {
                    value = database.getCollection(name, valueClass).find(eq(keyName, key)).first();
                }
                else
                {
                    Bson orQuery = softRemoveQuery(keyName, key);
                    value = database.getCollection(name, valueClass).find(orQuery).first();
                }

                if (value == null)
                {
                    return null;
                }
                return (V)value.getValue();
            }

            if (softRemove)
            {
                Bson orQuery = softRemoveQuery(keyName, key);
                return database.getCollection(name, clazz).find(orQuery).first();
            }
            else
            {
                TableManager.setLoading();
                V first;
                try
                {
                    first = database.getCollection(name, clazz).find(eq(keyName, key)).first();
                }
                finally
                {
                    TableManager.unsetLoading();
                }

                return first;
            }
        }
        catch (Exception e)
        {
            LOGGER.error("[Mongodb][find][name={}][key={}][class={}]", name, key, clazz.getSimpleName(), e);
        }
        return null;
    }

    private <K> Bson softRemoveQuery(String keyName, K key)
    {
        // 无软删除标记字段
        Bson query1 = Filters.and(eq(keyName, key), Filters.exists(SOFT_REMOVE_KEY, false));
        // 有软删除标记字段，且为false
        Bson query2 = Filters.and(eq(keyName, key), eq(SOFT_REMOVE_KEY, false));
        return Filters.or(query1, query2);
    }

    @Override
    public void put(String tableName, String keyName, Object key, Object value, DbState dbState, PatriciaTrie<Object> changedFields, long lastUptime)
    {
        Object translatedValue = ValueTranslator.translateValue(key, value, lastUptime);
        if (dbState == DbState.NOT_EXIST)
        {
            notExists.computeIfAbsent(tableName, k -> new LinkedList<>()).add(translatedValue);
        }
        else
        {
            changed.computeIfAbsent(tableName, k -> new LinkedList<>())
                    .add(new ChangedRecord(eq(keyName, key), translatedValue, dbState, changedFields, lastUptime));
        }
        tableClassMap.computeIfAbsent(tableName, k -> translatedValue.getClass());
    }

    @Override
    public void remove(String tableName, String keyName, Object key)
    {
        removed.computeIfAbsent(tableName, k -> new LinkedList<>()).add(eq(keyName, key));
    }

    @Override
    public void flush(boolean stop)
    {
        try
        {
            flushRemoved(removed);
            removed.clear();
            flushNotExist(notExists);
            notExists.clear();
            flushChanged(changed);
            changed.clear();
        }
        catch (Exception e)
        {
            LOGGER.error("[flushToMongodb]", e);
        }
    }

    @Override
    public void afterFlush()
    {
        doWriteMongodb(tableName2WriteModel);
        tableName2WriteModel = new ConcurrentHashMap<>();
    }

    private void doWriteMongodb(Map<String, List> tableName2WriteModel)
    {
        tableName2WriteModel.entrySet().parallelStream().forEach(entry -> {
            String tableName = entry.getKey();
            List operations = entry.getValue();
            try
            {
                if (operations.size() <= maxWriteBatchSize)
                {
                    if (LOGGER.isDebugEnabled())
                    {
                        logWriteKeys(tableName, operations);
                    }
                    database.getCollection(tableName).bulkWrite(operations, new BulkWriteOptions().ordered(false));
                }
                else
                {
                    splitBatchBulk(operations, subList -> {
                        if (LOGGER.isDebugEnabled())
                        {
                            logWriteKeys(tableName, subList);
                        }
                        database.getCollection(tableName, tableClassMap.get(tableName)).bulkWrite(subList, new BulkWriteOptions().ordered(false));
                    });
                }
            }
            catch (Exception e)
            {
                LOGGER.error("write mongodb error!tableName=" + tableName, e);
            }
        });

    }

    private static void logWriteKeys(String tableName, List operations)
    {
        List<Object> idList = new ArrayList<>();
        for (Object subItem : operations)
        {
            Bson filter = null;
            if (subItem instanceof ReplaceOneModel)
            {
                filter = ((ReplaceOneModel<?>)subItem).getFilter();
            }
            else if (subItem instanceof UpdateOneModel)
            {
                filter = ((UpdateOneModel<?>)subItem).getFilter();
            }
            if (filter != null)
            {
                Object id = getId(filter);
                if (id != null)
                {
                    idList.add(id);
                }
            }
        }
        LOGGER.debug("[Mongodb][bulkReplace][name={}][keys={}]", tableName, idList);
        LOGGER.debug("[Mongodb][bulkReplace][name={}][options={}]", tableName, operations);
    }

    @Override
    public <K, V> Table<K, V> createTable(int id, String name, String lockName, int localCacheSize, OceanTable<K, V> oceanTable, boolean isDoubleKeysTable)
    {
        return TableFactory.createMongodbTable(id, name, lockName, localCacheSize, oceanTable, isDoubleKeysTable);
    }

    private void flushRemoved(Map<String, Collection<Bson>> tmpCache)
    {
        if (!softRemove)
        {
            doFlushRemoved(tmpCache);
        }
        else
        {
            flushSoftRemove(tmpCache);
        }
    }

    @SuppressWarnings("checkstyle:UnnecessaryParentheses")
    private void doFlushRemoved(Map<String, Collection<Bson>> tmpCache)
    {
        // 并发执行BulkDelete操作
        tmpCache.entrySet().parallelStream().forEach(entry -> {
            String tableName = entry.getKey();
            Collection<Bson> values = entry.getValue();
            try
            {
                List operations = values.parallelStream().map(bson -> new DeleteOneModel<Document>(bson)).collect(Collectors.toList());
                if (operations.size() <= maxWriteBatchSize)
                {
                    database.getCollection(tableName).bulkWrite(operations, new BulkWriteOptions().ordered(false));
                    if (LOGGER.isDebugEnabled())
                    {
                        List<Object> idList = values.stream().map(MongodbStandaloneOceanDb::getId).collect(Collectors.toList());
                        LOGGER.debug("[Mongodb][bulkDelete][name={}][keys={}]", tableName, idList);
                    }
                }
                else
                {
                    splitBatchBulk(operations, (subList) -> {
                        // 处理一批
                        database.getCollection(tableName).bulkWrite(subList, new BulkWriteOptions().ordered(false));
                        if (LOGGER.isDebugEnabled())
                        {
                            List<Object> idList = new ArrayList<>();
                            for (Object subItem : subList)
                            {
                                Bson filter = ((DeleteOneModel<?>)subItem).getFilter();
                                Object id = getId(filter);
                                if (id != null)
                                {
                                    idList.add(id);
                                }
                            }
                            LOGGER.debug("[Mongodb][bulkDelete][name={}][keys={}]", tableName, idList);
                        }
                    });
                }
            }
            catch (Exception e)
            {
                List<Object> idList = values.stream().map(MongodbStandaloneOceanDb::getId).collect(Collectors.toList());
                LOGGER.error("[Mongodb][bulkDelete][name={}][keys={}]", tableName, idList, e);
            }
        });
    }

    @SuppressWarnings("checkstyle:UnnecessaryParentheses")
    private void flushSoftRemove(Map<String, Collection<Bson>> tmpCache)
    {
        // 并发执行BulkDelete操作
        tmpCache.entrySet().parallelStream().forEach(entry -> {
            String tableName = entry.getKey();
            Collection<Bson> values = entry.getValue();
            try
            {
                List operations = values.parallelStream().map(bson -> new UpdateOneModel<Document>(bson, Updates.set(SOFT_REMOVE_KEY, true)))
                                          .collect(Collectors.toList());
                if (operations.size() <= maxWriteBatchSize)
                {
                    database.getCollection(tableName).bulkWrite(operations, new BulkWriteOptions().ordered(false));
                    if (LOGGER.isDebugEnabled())
                    {
                        List<Object> idList = values.stream().map(MongodbStandaloneOceanDb::getId).collect(Collectors.toList());
                        LOGGER.debug("[Mongodb][bulkSoftRemove][name={}][keys={}]", tableName, idList);
                    }
                }
                else
                {
                    splitBatchBulk(operations, (subList) -> {
                        // 处理一批
                        database.getCollection(tableName).bulkWrite(subList, new BulkWriteOptions().ordered(false));
                        if (LOGGER.isDebugEnabled())
                        {
                            List<Object> idList = new ArrayList<>();
                            for (Object subItem : subList)
                            {
                                Bson filter = ((UpdateOneModel<?>)subItem).getFilter();
                                Object id = getId(filter);
                                if (id != null)
                                {
                                    idList.add(id);
                                }
                            }
                            LOGGER.debug("[Mongodb][bulkSoftRemove][name={}][keys={}]", tableName, idList);
                        }
                    });
                }
            }
            catch (Exception e)
            {
                List<Object> idList = values.stream().map(MongodbStandaloneOceanDb::getId).collect(Collectors.toList());
                LOGGER.error("[Mongodb][bulkSoftRemove][name={}][keys={}]", tableName, idList, e);
            }
        });
    }

    @SuppressWarnings("checkstyle:UnnecessaryParentheses")
    private void flushNotExist(Map<String, List<Object>> tmpCache)
    {
        // 执行Insert操作
        tmpCache.entrySet().parallelStream().forEach(entry -> {
            String tableName = entry.getKey();
            List<Object> values = entry.getValue();
            try
            {
                MongoCollection collection = database.getCollection(tableName, tableClassMap.get(tableName));
                if (values.size() <= maxWriteBatchSize)
                {
                    collection.insertMany(values, new InsertManyOptions().ordered(false));
                    if (LOGGER.isDebugEnabled())
                    {
                        List<Object> idList = values.stream().map(e -> ((ValueMap)e).toValueMap().get("tableKey__")).collect(Collectors.toList());
                        LOGGER.debug("[Mongodb][insertMany][name={}][keys={}]", tableName, idList);
                        LOGGER.debug("[Mongodb][insertMany][name={}][values={}]", tableName,
                                values.stream().map(e -> ((ValueMap)e).toValueMap()).collect(Collectors.toList()));
                    }
                }
                else
                {
                    splitBatchBulk(values, (subList) -> {
                        // 处理一批
                        collection.insertMany(subList, new InsertManyOptions().ordered(false));
                        if (LOGGER.isDebugEnabled())
                        {
                            List<Object> idList = new ArrayList<>();
                            for (Object subItem : subList)
                            {
                                Object id = ((ValueMap)subItem).toValueMap().get("tableKey__");
                                if (id != null)
                                {
                                    idList.add(id);
                                }
                            }
                            LOGGER.debug("[Mongodb][insertMany][name={}][keys={}]", tableName, idList);
                        }
                    });
                }
            }
            catch (Exception ex)
            {
                List<Object> idList = values.stream().map(e -> ((ValueMap)e).toValueMap().get("tableKey__")).collect(Collectors.toList());
                LOGGER.error("[Mongodb][insertMany][name={}][keys={}]", tableName, idList, ex);
            }
        });
    }

    @SuppressWarnings("checkstyle:UnnecessaryParentheses")
    private void flushChanged(Map<String, List<ChangedRecord>> tmpCache)
    {
        // 执行Upsert操作
        tmpCache.entrySet().parallelStream().forEach(entry -> {
            String tableName = entry.getKey();
            List<ChangedRecord> values = entry.getValue();
            try
            {
                List operations = values.parallelStream().map(this::toReplaceModel).collect(Collectors.toList());
                tableName2WriteModel.put(tableName, operations);
            }
            catch (Exception e)
            {
                List<Object> idList = values.stream().map(cr -> getId(cr.filterBson)).collect(Collectors.toList());
                List<Object> idList2 = values.stream().map(each -> ((ValueMap)each.value).toValueMap().get("tableKey__")).collect(Collectors.toList());
                LOGGER.error("[Mongodb][bulkReplace][name={}][keys={}][realIds={}]", tableName, idList, idList2, e);
            }
        });
    }

    /**
     * 分批进行批处理
     *
     * @param allOperations 所有db操作list
     * @param onceBatchConsumer 某一批次DB操作的逻辑
     */
    private void splitBatchBulk(List allOperations, Consumer<List> onceBatchConsumer)
    {
        int startIndex = 0;
        int totalSize = allOperations.size();
        List<List> list = new ArrayList<>();
        while (startIndex < totalSize)
        {
            int endIndex = Math.min(startIndex + maxWriteBatchSize, totalSize);
            List subList = allOperations.subList(startIndex, endIndex);
            // 处理一批
            list.add(subList);
            startIndex += maxWriteBatchSize;
        }
        list.parallelStream().forEach(onceBatchConsumer);
    }

    private WriteModel<?> toReplaceModel(ChangedRecord cr)
    {
        preProcessMapChange(cr.changedFields);
        if (cr.changedFields.isEmpty())
        {
            //replace, no more detail change trace
            return new ReplaceOneModel<>(cr.filterBson, copyObj(cr.value), cr.replaceOptions());
        }

        OrderedMapIterator<String, Object> iterator = cr.changedFields.mapIterator();
        Set<String> ignoreFieldNames = new HashSet<>();
        // list set map 结构变化了（发生add put remove clear 等操作），对集合做全量更新， 忽略内部嵌套子结构增量变化记录
        while (iterator.hasNext())
        {
            String fieldName = iterator.next();
            if (ignoreFieldNames.contains(fieldName))
            {
                continue;
            }
            SortedMap<String, Object> prefixedMap = cr.changedFields.prefixMap(fieldName + ".");
            Set<String> prefixedFieldNames = prefixedMap.keySet();
            for (String prefixedFieldName : prefixedFieldNames)
            {
                if (prefixedFieldName.equals(fieldName))
                {
                    continue;
                }
                ignoreFieldNames.add(prefixedFieldName);
            }
        }

        List<Bson> updates = new ArrayList<>();
        while (iterator.hasPrevious())
        {
            String fieldName = iterator.previous();
            if (ignoreFieldNames.contains(fieldName))
            {
                continue;
            }
            Object value = cr.changedFields.get(fieldName);
            if (value != null)
            {
                updates.add(Updates.set(fieldName, copyObj(cr.changedFields.get(fieldName))));
            }
            else
            {
                updates.add(Updates.unset(fieldName));
            }
        }
        updates.add(Updates.set("lastUpdateTime__", cr.getLastUptime()));
        Bson combine = Updates.combine(updates);
        return new UpdateOneModel<>(cr.filterBson, combine);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    Object copyObj(Object obj)
    {
        if (obj instanceof Bean)
        {
            Bean bean = (Bean)obj;
            return bean.copy();
        }
        if (obj instanceof List)
        {
            List list = (List)obj;
            ArrayList objects = new ArrayList(list.size());
            for (Object o : list)
            {
                objects.add(copyObj(o));
            }
            return objects;
        }
        if (obj instanceof Map)
        {
            Map map = (Map)obj;
            HashMap objects = new HashMap(map.size());
            for (Object e : map.entrySet())
            {
                Map.Entry entry = (Map.Entry)e;
                objects.put(entry.getKey(), copyObj(entry.getValue()));
            }
            return objects;
        }
        if (obj instanceof Set)
        {
            Set set = (Set)obj;
            HashSet objects = new HashSet<>(set.size());
            for (Object o : set)
            {
                objects.add(copyObj(o));
            }
            return objects;
        }
        return obj;
    }

    private void preProcessMapChange(PatriciaTrie<Object> changedFields)
    {
        if (changedFields.isEmpty())
        {
            return;
        }
        OrderedMapIterator<String, Object> iterator = changedFields.mapIterator();
        Set<String> ignoreFieldNames = new HashSet<>();
        Map<String, Object> splitField = new HashMap<>();
        Set<String> removeMapField = new HashSet<>();
        while (iterator.hasNext())
        {
            String fieldName = iterator.next();
            Object value = iterator.getValue();
            if (value instanceof MapChangeMerger)
            {
                MapChangeMerger mapChangeMerger = (MapChangeMerger)value;
                for (Object k : mapChangeMerger.getRemoved())
                {
                    splitField.put(fieldName + "." + k.toString(), null);
                }
                for (Map.Entry<Object, Object> entry : mapChangeMerger.getAdded().entrySet())
                {
                    splitField.put(fieldName + "." + entry.getKey().toString(), entry.getValue());
                }
                removeMapField.add(fieldName);
            }
        }
        for (String mapField : removeMapField)
        {
            changedFields.remove(mapField);
        }
        changedFields.putAll(splitField);
    }

    /**
     * 从Bson里把_id字段提取出来
     *
     * @param bson 用于delete或者replace操作的filter bson，内含_id字段
     * @return _id字段的值
     */
    private static Object getId(Bson bson)
    {
        BsonValue bsonValue = bson.toBsonDocument().get("_id");
        switch (bsonValue.getBsonType())
        {
            case INT32:
                return bsonValue.asInt32().getValue();
            case INT64:
                return bsonValue.asInt64().getValue();
            case STRING:
                return bsonValue.asString().getValue();
            default:
                return null;
        }
    }

    @Override
    public void flushHotKeysV1(String tableName, List<Object> hotKeys)
    {
        Document value = new Document().append("id", tableName).append("hotKeys", hotKeys);
        database.getCollection("_TableName2HotKeys").replaceOne(eq("id", tableName), value, new ReplaceOptions().upsert(true));
    }

    @Override
    public <K, V> void flushHotKeysV2(String tableName, ConcurrentHashMap<K, Long> key2changeTime, Class<V> valueClass)
    {
        if (key2changeTime.isEmpty())
        {
            return;
        }
        Class keyType;
        try
        {
            var method = Arrays.stream(valueClass.getDeclaredMethods()).filter(m -> m.getName().equals("unmarshalKey"))
                                 .filter(m -> !m.getGenericReturnType().equals(Object.class)).findFirst().get();
            keyType = (Class)method.getGenericReturnType();
        }
        catch (Exception e)
        { //can not happen
            LOGGER.error("[Mongodb][flushHotKeys]value not contains id field [table_name={}]", tableName);
            return;
        }

        List operations = key2changeTime.entrySet().stream().map(entry -> {
            Object kv = ValueTranslator.translateValue(entry.getKey(), entry.getValue(), entry.getValue());
            return new ReplaceOneModel<>(eq("_id", entry.getKey()), kv, new ReplaceOptions().upsert(true));
        }).collect(Collectors.toList());

        Class<?> keyValueType = ValueTranslator.translateClass(keyType, Long.class);
        if (keyValueType == Long.class)
        {
            LOGGER.error("[Mongodb][flushHotKeys]unexpected key type [table_name={}][key_type={}]", tableName, keyType);
            return;
        }
        MongoCollection<?> collection = database.getCollection("__" + tableName + "_" + "changeTime__", keyValueType);
        collection.createIndex(Indexes.ascending("value"));
        BulkWriteResult bulkWriteResult = collection.bulkWrite(operations, new BulkWriteOptions().ordered(false));
        LOGGER.debug(bulkWriteResult.toString());
    }

    @Override
    public Set<?> loadHotKeysV1(String tableName)
    {
        Document next = database.getCollection("_TableName2HotKeys").find(eq("_id", tableName)).cursor().next();
        @SuppressWarnings("unchecked") Set<?> hotKeys = new HashSet<>((List<?>)next.get("hotKeys"));
        return hotKeys;
    }

    @Override
    public MongoDatabase getDatabase()
    {
        return database;
    }

    @Override
    @SuppressWarnings("checkstyle:MethodTypeParameterName")
    public <K1, K2, V> Map<K2, V> traverseByFirstKey(String name, String firstKeyName, Object firstKey, Class<V> clazz)
    {
        Map<K2, V> values = new HashMap<>();
        try (MongoCursor<KeyValueWrapper> cursor = database.getCollection(name, KeyValueWrapper.class).find(eq(firstKeyName, firstKey)).iterator())
        {
            while (cursor.hasNext())
            {
                KeyValueWrapper<K1, K2, V> value = (KeyValueWrapper<K1, K2, V>)cursor.next();
                values.put(value.k2, value.value);
            }
        }
        return values;
    }

    @Override
    public <V> Set<Object> loadHotKeysV2(String tableName, Class<V> valueClass)
    {
        try
        {
            Class keyType;
            Field field;

            var method = Arrays.stream(valueClass.getDeclaredMethods()).filter(m -> m.getName().equals("unmarshalKey"))
                                 .filter(m -> !m.getGenericReturnType().equals(Object.class)).findFirst().get();
            keyType = (Class)method.getGenericReturnType();
            Class<?> keyValueType = ValueTranslator.translateClass(keyType, Long.class);
            field = keyValueType.getSuperclass().getDeclaredField("id");
            field.setAccessible(true);

            if (keyValueType == null)
            { //can not happen
                LOGGER.error("[Mongodb][flushHotKeys]unexpected key type [table_name={}][key_type={}]", tableName, keyType);
                return Collections.emptySet();
            }
            long timeLimit = TimeUtils.timeMills() - this.hotspotManger.getUpdateTime(tableName);
            Set<Object> hotKeys = new HashSet<>();
            var cursor = database.getCollection("__" + tableName + "_" + "changeTime__", keyValueType).find(gte("value", timeLimit)).cursor();
            while (cursor.hasNext())
            {
                try
                {
                    hotKeys.add(field.get(cursor.next()));
                }
                catch (IllegalAccessException e)
                { //can not happen
                    return Collections.emptySet();
                }
            }

            {
                Document next = database.getCollection("_TableName2HotKeys").find(eq("id", tableName)).cursor().next();
                hotKeys.addAll((List<?>)next.get("hotKeys"));
            }
            return hotKeys;
        }
        catch (Exception e)
        {
            LOGGER.error("[Mongodb][flushHotKeys]unexpected key type [table_name={}][err={}]", tableName, e.getMessage());
            return Collections.emptySet();
        }

    }
}
