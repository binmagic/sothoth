package sothoth.ocean.db.mongodb;

import com.alibaba.fastjson.JSON;
import com.mongodb.MongoClientSettings;
import com.mongodb.bulk.BulkWriteResult;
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
import meta.common.util.Pair;
import meta.common.util.TimeUtils;
import org.apache.commons.collections4.OrderedMapIterator;
import org.apache.commons.collections4.trie.PatriciaTrie;
import org.bson.BsonDocument;
import org.bson.BsonDocumentWrapper;
import org.bson.BsonValue;
import org.bson.Document;
import org.bson.codecs.configuration.CodecProvider;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import org.bson.conversions.Bson;
import org.reactivestreams.Subscriber;
import org.reactivestreams.Subscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.ocean.Ocean;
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

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static com.mongodb.MongoClientSettings.getDefaultCodecRegistry;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.gte;
import static org.bson.codecs.configuration.CodecRegistries.fromCodecs;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

/**
 * Ocean 的 MongoDB 集群落库实现，对应配置 {@code ocean.storageEngine = mongodb_cluster}。
 *
 * <p>定位：以「整轮 flush 要么全成、要么全不成」换数据一致性与可恢复性。持有三个客户端：
 * 同步 {@code mongoClient}（读 / 索引 / 取自增 key）、reactivestreams 异步
 * {@code asyncMongoClient}（承载事务化批量写）、以及可选冷库 {@code mongoClient2}
 * （由 {@code uri2}/{@code database2} 配置，用于冷热分离）。</p>
 *
 * <p><b>落库模型</b>：{@code flush} 在 {@code asyncClientSession} 上开事务，依次执行
 * {@code flushRemoved} / {@code flushNotExist} / {@code flushUpdate}，把所有异步写的
 * subscriber 收进 {@code subscribers} 后逐个 {@code await(60s)}。全部成功才
 * {@code commitTransaction()}；任一步失败则置 {@code writeResult=false} 并
 * {@code abortTransaction()} 整轮回滚。{@code clean()} 在判完结果之后才执行，
 * 不会在失败时先把脏数据清掉。</p>
 *
 * <p><b>失败兜底（本类相对 {@link MongodbStandaloneOceanDb} 的核心价值）</b>：</p>
 * <ul>
 *   <li>写失败 → {@code writeDirtyDataToFile()} 把脏数据序列化到 {@code dirtyDataLogs/}，
 *       避免随进程退出丢失；</li>
 *   <li>{@code flushFailCount} 累加，超过 {@code maxFlushFailCount} 即
 *       {@code triggerStopHook()} 主动停 JVM，用停服换「不再继续丢数据」；</li>
 *   <li>{@code beforeFlush()} / {@code start()} 调用
 *       {@code readDirtyDataFromFileAndFlush()} 重放落盘的脏数据，重放期间
 *       {@code isFlushDirtyDataFile} 为 true 以避免重复记账；</li>
 *   <li>{@code start()} 时若残留脏数据仍 flush 失败（{@code flushFailCount > 0}），
 *       直接拒绝启服，防止带着未落库数据对外服务；</li>
 *   <li>{@code hasPreDirtyData} 为真时本轮不再走事务，直接落盘后返回，
 *       保证旧脏数据先于新数据处理。</li>
 * </ul>
 *
 * <p>代价：事务 + 逐 subscriber 等待（单个 {@code await} 上限 60s）比 Standalone 的
 * 裸并行 {@code bulkWrite} 更重，且依赖副本集 / 分片集群才支持多文档事务。</p>
 *
 * @see MongodbStandaloneOceanDb 无事务、无兜底的轻量实现（china 正式服当前采用）
 */
public class MongodbClusterOceanDb implements Mongodb
{
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    private static final String TABLE_IDX = "tableIdx";
    /**
     * 软删除标记
     */
    private static final String SOFT_REMOVE_KEY = "_removed";

    static String DIRTY_DATA_DIR = "dirtyDataLogs/";
    private MongoClient mongoClient;
    // 冷库
    private MongoClient mongoClient2;
    private com.mongodb.reactivestreams.client.MongoClient asyncMongoClient;
    private com.mongodb.reactivestreams.client.ClientSession asyncClientSession;
    private MongoDatabase database;
    // 冷库
    private MongoDatabase database2;
    private com.mongodb.reactivestreams.client.MongoDatabase asyncDataBase;
    private Map<String, List<Object>> notExists = new HashMap<>();
    /**
     * key:集合名字<br> value:所有要删除文档的filterBson集合
     */
    private Map<String, Collection<Bson>> removed = new HashMap<>();
    /**
     * key:集合名字<br> value:所有要替换的文档
     */
    private Map<String, List<ChangedRecord>> changed = new HashMap<>();
    private Map<String, List> tableName2WriteModel = new ConcurrentHashMap<>();
    private final Map<String, Class<?>> tableClassMap = new HashMap<>();
    private int maxWriteBatchSize = 1000;
    private boolean softRemove;
    private boolean recordStatus = false;
    private HotspotManger hotspotManger;

    int flushFailCount;
    int maxFlushFailCount;

    boolean isFlushDirtyDataFile = false;
    boolean hasPreDirtyData = true;

    Set<SubscriberHelpers.ObservableSubscriber> subscribers = new HashSet<>();

    private SubscriberHelpers.ObservableSubscriber getObservableSubscriber()
    {
        SubscriberHelpers.ObservableSubscriber<Object> subscriber = new SubscriberHelpers.ObservableSubscriber<>();
        subscribers.add(subscriber);
        return subscriber;
    }

    public void setHotspotManger(HotspotManger hotspotManger)
    {
        this.hotspotManger = hotspotManger;
    }

    @Override
    public void init(Conf conf) throws Exception
    {
        MongodbConfig mongodb = conf.getMongodb();
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).register(new MapPropertyCodecProvider()).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(fromCodecs(new KeyValueWrapperCodec(this), new OctetsCodec(), new NumberStringCodec()),
                getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        MongoClientSettings settings = mongodb.getMongoClientSettings();

        initMongoClient(mongodb, settings, pojoCodecRegistry);
        initMongoClient2(mongodb, pojoCodecRegistry);
        initAsyncMongoClient(mongodb, settings, pojoCodecRegistry);

        int tmpSize = mongodb.getMaxWriteBatchSize();
        if (tmpSize > 0)
        {
            maxWriteBatchSize = tmpSize;
        }
        maxFlushFailCount = mongodb.getMaxFlushFailCount();
        softRemove = mongodb.isSoftRemove();
        recordStatus = conf.isRecordStatus();

        setHotspotManger(HotspotManger.getInstance());
        startMongodbReactiveSession();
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

    private void initMongoClient2(MongodbConfig config, CodecRegistry codecRegistry)
    {
        if (config.getUri2() != null)
        {
            mongoClient2 = MongoClients.create(config.getUri2());
            database2 = mongoClient2.getDatabase(config.getDatabase2()).withCodecRegistry(codecRegistry);
        }
    }

    private void initAsyncMongoClient(MongodbConfig config, MongoClientSettings settings, CodecRegistry codecRegistry)
    {
        if (settings != null)
        {
            asyncMongoClient = com.mongodb.reactivestreams.client.MongoClients.create(settings);
        }
        else
        {
            asyncMongoClient = com.mongodb.reactivestreams.client.MongoClients.create(config.getUri());
        }
        asyncDataBase = asyncMongoClient.getDatabase(config.getDatabase()).withCodecRegistry(codecRegistry);
    }

    private void startMongodbReactiveSession()
    {

        CountDownLatch latch = new CountDownLatch(1);
        Subscriber<com.mongodb.reactivestreams.client.ClientSession> startSession = new Subscriber<>()
        {
            @Override
            public void onSubscribe(Subscription s)
            {
                s.request(1);
            }

            @Override
            public void onNext(com.mongodb.reactivestreams.client.ClientSession clientSession)
            {
                asyncClientSession = clientSession;
            }

            @Override
            public void onError(Throwable t)
            {
                LOGGER.error("mongodb session start failed", t);
            }

            @Override
            public void onComplete()
            {
                latch.countDown();
            }

        };
        asyncMongoClient.startSession().subscribe(startSession);
        try
        {
            if (!latch.await(10, TimeUnit.SECONDS))
            {
                throw new RuntimeException("mongodb session start failed");
            }
        }
        catch (InterruptedException e)
        {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void start(ScheduledExecutorService executorService)
    {
        readDirtyDataFromFileAndFlush();
        if (flushFailCount > 0)
        {   //启服flush脏数据出错不能启服
            LOGGER.error("flush existing dirty data fail");
            Ocean.getInstance().triggerStopHook();
        }
    }

    @Override
    public void shutdown()
    {
        mongoClient.close();
        if (mongoClient2 != null)
        {
            mongoClient2.close();
        }
        if (asyncMongoClient != null)
        {
            asyncMongoClient.close();
        }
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
                Value<?, ?> value;
                if (!softRemove)
                {
                    value = doFind(name, eq(keyName, key), valueClass);
                }
                else
                {
                    Bson orQuery = softRemoveQuery(keyName, key);
                    value = doFind(name, orQuery, valueClass);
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
                return doFind(name, orQuery, clazz);
            }
            else
            {
                TableManager.setLoading();
                V first;
                try
                {
                    first = doFind(name, eq(keyName, key), clazz);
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

    private <K, V> V doFind(String name, Bson key, Class<V> clazz)
    {
        V value = database.getCollection(name, clazz).find(key).first();
        if (value == null && database2 != null)
        { //冷库查询
            value = database2.getCollection(name, clazz).find(key).first();
            if (value != null)
            {   //冷库查到，更新热库
                try
                {
                    Field field = value.getClass().getDeclaredField("lastUpdateTime__");
                    field.setAccessible(true);
                    field.set(value, TimeUtils.timeMills());
                    database.getCollection(name, clazz).insertOne(value);
                }
                catch (Exception e)
                { //getNoLock 存在 key 冲突， 可能有并发更新， 忽略

                }
                LOGGER.info("[Mongodb][doFind]reload cold data: table={}, key={}", name, key.toBsonDocument().toJson());
            }
        }
        return value;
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
            if (!isFlushDirtyDataFile)
            {
                recordChanged(changed);
            }
            if (hasPreDirtyData)
            {   //还有先前的脏数据没写库,只能临时写文件了
                writeDirtyDataToFile();
                clean();
                return;
            }
            subscribers.clear();
            asyncClientSession.startTransaction();
            AtomicBoolean writeResult = new AtomicBoolean(true);
            try
            {
                flushRemoved(removed);
                flushNotExist(notExists);
                flushUpdate();
            }
            catch (Exception e)
            {
                writeResult.set(false);
                LOGGER.error("flush error", e);
            }
            subscribers.forEach(subscriber -> {
                try
                {
                    subscriber.await(60, TimeUnit.SECONDS);
                }
                catch (Throwable e)
                {
                    writeResult.set(false);
                    LOGGER.error("write mongodb error", e);
                }
            });
            if (writeResult.get())
            {
                SubscriberHelpers.ObservableSubscriber s = new SubscriberHelpers.ObservableSubscriber();
                asyncClientSession.commitTransaction().subscribe(s);
                try
                {
                    s.await(60, TimeUnit.SECONDS);
                }
                catch (Throwable e)
                {
                    writeResult.set(false);
                    LOGGER.error("commit mongodb transaction error", e);
                }
            }
            else
            {
                SubscriberHelpers.ObservableSubscriber s = new SubscriberHelpers.ObservableSubscriber();
                asyncClientSession.abortTransaction().subscribe(s);
                try
                {
                    s.await(60, TimeUnit.SECONDS);
                }
                catch (Throwable e)
                {
                    LOGGER.error("abort mongodb transaction error", e);
                }
                LOGGER.error("abort mongodb transaction");
            }

            if (!writeResult.get())
            {
                if (!isFlushDirtyDataFile)
                {
                    writeDirtyDataToFile();
                }
                flushFailCount++;
                if (flushFailCount > maxFlushFailCount)
                {
                    LOGGER.error("flush fail max, stop jvm");
                    Ocean.getInstance().triggerStopHook();
                }
            }
            clean();
        }
        catch (Exception e)
        {
            LOGGER.error("[flushToMongodb]", e);
        }
    }

    private void clean()
    {
        // clean
        tableName2WriteModel = new ConcurrentHashMap<>();
        changed.clear();
        notExists.clear();
        removed.clear();
    }

    @Override
    public void afterFlush()
    {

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

    @Override
    public void beforeFlush()
    {
        readDirtyDataFromFileAndFlush();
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

    @SuppressWarnings("checkstyle:UnnecessaryParentheses, unchecked, rawtypes")
    private void doFlushRemoved(Map<String, Collection<Bson>> tmpCache)
    {
        // 并发执行BulkDelete操作
        tmpCache.entrySet().forEach(entry -> {
            String tableName = entry.getKey();
            Collection<Bson> values = entry.getValue();
            List operations = values.stream().map(bson -> new DeleteOneModel<Document>(bson)).collect(Collectors.toList());
            asyncDataBase.getCollection(tableName).bulkWrite(asyncClientSession, operations, new BulkWriteOptions().ordered(false))
                    .subscribe(getObservableSubscriber());
            if (database2 != null)
            {
                database2.getCollection(tableName).bulkWrite(operations, new BulkWriteOptions().ordered(false));
            }
            if (LOGGER.isDebugEnabled())
            {
                List<Object> idList = values.stream().map(MongodbClusterOceanDb::getId).collect(Collectors.toList());
                LOGGER.debug("[Mongodb][bulkDelete][name={}][keys={}]", tableName, idList);
            }
        });
    }

    @SuppressWarnings("checkstyle:UnnecessaryParentheses, unchecked, rawtypes")
    private void flushSoftRemove(Map<String, Collection<Bson>> tmpCache)
    {
        // 并发执行BulkDelete操作
        tmpCache.entrySet().forEach(entry -> {
            String tableName = entry.getKey();
            Collection<Bson> values = entry.getValue();
            List operations = values.stream().map(bson -> new UpdateOneModel<Document>(bson, Updates.set(SOFT_REMOVE_KEY, true))).collect(Collectors.toList());
            asyncDataBase.getCollection(tableName).bulkWrite(asyncClientSession, operations, new BulkWriteOptions().ordered(false))
                    .subscribe(getObservableSubscriber());
            if (LOGGER.isDebugEnabled())
            {
                List<Object> idList = values.stream().map(MongodbClusterOceanDb::getId).collect(Collectors.toList());
                LOGGER.debug("[Mongodb][bulkSoftRemove][name={}][keys={}]", tableName, idList);
            }
        });
    }

    @SuppressWarnings("checkstyle:UnnecessaryParentheses,unchecked,rawtypes")
    private void flushNotExist(Map<String, List<Object>> tmpCache)
    {
        // 执行Insert操作
        tmpCache.entrySet().stream().forEach(entry -> {
            String tableName = entry.getKey();
            List values = entry.getValue();
            if (isFlushDirtyDataFile)
            {
                asyncDataBase.getCollection(tableName, BsonDocument.class).insertMany(asyncClientSession, values, new InsertManyOptions().ordered(false))
                        .subscribe(getObservableSubscriber());
            }
            else
            {
                asyncDataBase.getCollection(tableName, tableClassMap.get(tableName))
                        .insertMany(asyncClientSession, values, new InsertManyOptions().ordered(false)).subscribe(getObservableSubscriber());
            }
            if (LOGGER.isDebugEnabled())
            {
                List keys = (List)values.stream().filter(e -> e instanceof ValueMap).map(e -> ((ValueMap)e).toValueMap().get("tableKey__"))
                                          .collect(Collectors.toList());
                if (keys.size() > 0)
                {
                    LOGGER.debug("[Mongodb][insertMany][name={}][keys={}]", tableName, keys);
                    LOGGER.debug("[Mongodb][insertMany][name={}][values={}]", tableName,
                            values.stream().map(e -> ((ValueMap)e).toValueMap()).collect(Collectors.toList()));
                }
                else
                {
                    keys = (List)values.stream().filter(e -> e instanceof BsonDocument).map(e -> ((BsonDocument)e).get("_id")).collect(Collectors.toList());
                    LOGGER.debug("[Mongodb][insertMany][name={}][keys={}]", tableName, keys);
                    LOGGER.debug("[Mongodb][insertMany][name={}][values={}]", tableName, values);
                }
            }
        });
    }

    @SuppressWarnings("checkstyle:UnnecessaryParentheses,rawtypes")
    private void recordChanged(Map<String, List<ChangedRecord>> tmpCache)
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

    @SuppressWarnings("checkstyle:UnnecessaryParentheses,unchecked,rawtypes")
    private void flushUpdate()
    {
        tableName2WriteModel.entrySet().forEach(entry -> {
            String tableName = entry.getKey();
            com.mongodb.reactivestreams.client.MongoCollection<?> collection =
                    isFlushDirtyDataFile ? asyncDataBase.getCollection(tableName) : asyncDataBase.getCollection(tableName, tableClassMap.get(tableName));
            List operations = entry.getValue();
            collection.bulkWrite(asyncClientSession, operations, new BulkWriteOptions().ordered(false)).subscribe(getObservableSubscriber());
            if (LOGGER.isDebugEnabled())
            {
                logWriteKeys(tableName, operations);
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
        Class<?> keyType;
        try
        {
            var method = Arrays.stream(valueClass.getDeclaredMethods()).filter(m -> m.getName().equals("unmarshalKey"))
                                 .filter(m -> !m.getGenericReturnType().equals(Object.class)).findFirst().get();
            keyType = (Class<?>)method.getGenericReturnType();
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
    public <V> Set<Object> loadHotKeysV2(String tableName, Class<V> valueClass)
    {
        try
        {
            Class<?> keyType;
            Field field;

            var method = Arrays.stream(valueClass.getDeclaredMethods()).filter(m -> m.getName().equals("unmarshalKey"))
                                 .filter(m -> !m.getGenericReturnType().equals(Object.class)).findFirst().get();
            keyType = (Class<?>)method.getGenericReturnType();
            Class<?> keyValueType = ValueTranslator.translateClass(keyType, Long.class);
            if (keyValueType == null)
            { //can not happen
                LOGGER.error("[Mongodb][flushHotKeys]unexpected key type [table_name={}][key_type={}]", tableName, keyType);
                return Collections.emptySet();
            }
            field = keyValueType.getSuperclass().getDeclaredField("id");
            field.setAccessible(true);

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
    public MongoDatabase getDatabase()
    {
        return database;
    }

    @SuppressWarnings("rawtypes")
    public void writeDirtyDataToFile()
    {
        DirtyData dirtyData = new DirtyData();
        {
            Map<String, List<String>> temp = new HashMap<>();
            for (Map.Entry<String, Collection<Bson>> entry : removed.entrySet())
            {
                List<String> list = new ArrayList<>(entry.getValue().size());
                for (Bson bson : entry.getValue())
                {
                    list.add(bson.toBsonDocument().toJson());
                }
                temp.put(entry.getKey(), list);
            }
            dirtyData.setRemoved(temp);
        }
        {
            Map<String, List<String>> temp = new HashMap<>();
            for (Map.Entry<String, List<Object>> e : notExists.entrySet())
            {
                List<String> list = new ArrayList<>(e.getValue().size());
                for (Object doc : e.getValue())
                {
                    list.add(BsonDocumentWrapper.asBsonDocument(doc, database.getCodecRegistry()).toJson());
                }
                temp.put(e.getKey(), list);
            }
            dirtyData.setNotExists(temp);
        }

        {
            Map<String, List<Pair<String, String>>> replacesTemp = new HashMap<>();
            Map<String, List<Pair<String, String>>> updatesTemp = new HashMap<>();
            for (Map.Entry<String, List> e : tableName2WriteModel.entrySet())
            {
                for (Object record : e.getValue())
                {
                    if (record instanceof ReplaceOneModel)
                    {
                        ReplaceOneModel replaceOneModel = (ReplaceOneModel)record;
                        replacesTemp.computeIfAbsent(e.getKey(), k -> new ArrayList<>(e.getValue().size()))
                                .add(new Pair<>(replaceOneModel.getFilter().toBsonDocument().toJson(),
                                        BsonDocumentWrapper.asBsonDocument(replaceOneModel.getReplacement(), database.getCodecRegistry()).toJson()));
                    }
                    else if (record instanceof UpdateOneModel)
                    {
                        UpdateOneModel model = (UpdateOneModel)record;
                        updatesTemp.computeIfAbsent(e.getKey(), k -> new ArrayList<>(e.getValue().size()))
                                .add(new Pair<>(model.getFilter().toBsonDocument().toJson(),
                                        BsonDocumentWrapper.asBsonDocument(model.getUpdate(), database.getCodecRegistry()).toJson()));
                    }
                }
            }
            dirtyData.setReplaces(replacesTemp);
            dirtyData.setUpdates(updatesTemp);
        }

        String fileName = TimeUtils.now() + "-DirtyDataLog";
        fileName = fileName.replaceAll("[\\s:.]", "-") + ".json";
        try
        {
            File file = new File(DIRTY_DATA_DIR + fileName);
            if (!file.exists())
            {
                file.getParentFile().mkdirs();
                file.createNewFile();
            }
            FileWriter fileWriter = new FileWriter(file, true);
            BufferedWriter bufferWriter = new BufferedWriter(fileWriter);
            String jsonString = JSON.toJSONString(dirtyData);
            bufferWriter.write(jsonString);
            bufferWriter.close();
            fileWriter.close();
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
    }

    public void readDirtyDataFromFileAndFlush()
    {
        hasPreDirtyData = false;
        File directory = new File(DIRTY_DATA_DIR);
        if (directory.listFiles() == null)
        {
            return;
        }
        List<File> files = Arrays.stream(Objects.requireNonNull(directory.listFiles())).filter(f -> f.getName().endsWith(".json")).collect(Collectors.toList());
        files.sort(Comparator.comparing(File::getName));
        DirtyData dirtyData;
        for (File file : files)
        {
            try
            {
                BufferedReader reader = new BufferedReader(new FileReader(file));
                dirtyData = JSON.parseObject(reader.readLine(), DirtyData.class);
                reader.close();
            }
            catch (Exception e)
            {
                throw new RuntimeException(e);
            }
            if (dirtyData == null)
            {
                continue;
            }

            {
                removed = new HashMap<>();
                for (Map.Entry<String, List<String>> entry : dirtyData.removed.entrySet())
                {
                    List<Bson> list = new ArrayList<>(entry.getValue().size());
                    for (String key : entry.getValue())
                    {
                        list.add(Document.parse(key));
                    }
                    removed.put(entry.getKey(), list);
                }
            }

            {
                notExists = new HashMap<>();
                for (Map.Entry<String, List<String>> entry : dirtyData.notExists.entrySet())
                {
                    List<Object> list = new ArrayList<>(entry.getValue().size());
                    for (String key : entry.getValue())
                    {
                        list.add(BsonDocument.parse(key));
                    }
                    notExists.put(entry.getKey(), list);
                }
            }

            {
                tableName2WriteModel = new HashMap<>();
                for (Map.Entry<String, List<Pair<String, String>>> entry : dirtyData.updates.entrySet())
                {
                    List<Object> list = new ArrayList<>(entry.getValue().size());
                    for (Pair<String, String> pair : entry.getValue())
                    {
                        list.add(new UpdateOneModel(Document.parse(pair.getKey()), Document.parse(pair.getValue())));
                    }
                    tableName2WriteModel.put(entry.getKey(), list);
                }
                for (Map.Entry<String, List<Pair<String, String>>> entry : dirtyData.replaces.entrySet())
                {
                    List<Object> list = tableName2WriteModel.getOrDefault(entry.getKey(), new ArrayList<>(entry.getValue().size()));
                    for (Pair<String, String> pair : entry.getValue())
                    {
                        list.add(new ReplaceOneModel(Document.parse(pair.getKey()), BsonDocument.parse(pair.getValue()), new ReplaceOptions().upsert(true)));
                    }
                    tableName2WriteModel.putIfAbsent(entry.getKey(), list);
                }
            }

            isFlushDirtyDataFile = true;
            int oldCount = flushFailCount;
            flush(false);
            if (flushFailCount > oldCount)
            {   //失败
                hasPreDirtyData = true;
                break;
            }
            else
            {
                file.delete();
            }
        }
        isFlushDirtyDataFile = false;
    }

    static class DirtyData
    {
        Map<String, List<String>> removed;
        Map<String, List<String>> notExists;
        Map<String, List<Pair<String, String>>> updates;
        Map<String, List<Pair<String, String>>> replaces;

        public Map<String, List<Pair<String, String>>> getUpdates()
        {
            return updates;
        }

        public void setUpdates(Map<String, List<Pair<String, String>>> updates)
        {
            this.updates = updates;
        }

        public Map<String, List<Pair<String, String>>> getReplaces()
        {
            return replaces;
        }

        public void setReplaces(Map<String, List<Pair<String, String>>> replaces)
        {
            this.replaces = replaces;
        }

        public Map<String, List<String>> getRemoved()
        {
            return removed;
        }

        public void setRemoved(Map<String, List<String>> removed)
        {
            this.removed = removed;
        }

        public Map<String, List<String>> getNotExists()
        {
            return notExists;
        }

        public void setNotExists(Map<String, List<String>> notExists)
        {
            this.notExists = notExists;
        }

    }

}
