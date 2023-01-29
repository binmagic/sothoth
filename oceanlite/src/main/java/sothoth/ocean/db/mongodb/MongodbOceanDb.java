package sothoth.ocean.db.mongodb;

import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.BulkWriteOptions;
import com.mongodb.client.model.DeleteOneModel;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.WriteModel;
import meta.common.logging.Logger;
import org.bson.Document;
import org.bson.codecs.IntegerCodec;
import org.bson.codecs.LongCodec;
import org.bson.codecs.StringCodec;
import org.bson.codecs.configuration.CodecProvider;
import org.bson.codecs.configuration.CodecRegistries;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import org.bson.conversions.Bson;
import sothoth.ocean.base.Conf;
import sothoth.ocean.base.MongodbConfig;
import sothoth.ocean.db.OceanDb;
import sothoth.ocean.db.mongodb.value.Value;
import sothoth.ocean.db.mongodb.value.ValueTranslator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ScheduledExecutorService;

import static com.mongodb.MongoClientSettings.getDefaultCodecRegistry;
import static com.mongodb.client.model.Filters.eq;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

public class MongodbOceanDb implements OceanDb
{
    private static final String TABLE_IDX = "tableIdx";
    private MongoClient mongoClient;
    private MongoDatabase database;
    /**
     * key:集合名字<br> value:所有要删除文档的filterBson集合
     */
    private Map<String, Collection<Bson>> removed = new HashMap<>();
    /**
     * key:集合名字<br> value:所有要替换的文档，key:替换操作的查询filterBson，value:新替换的文档pojo对象
     */
    private Map<String, Map<Bson, Object>> changed = new HashMap<>();
    private final Map<String, List<WriteModel<Document>>> collectionName2DeleteBulkItems = new HashMap<>();
    private final Map<String, List<WriteModel<?>>> collectionName2ReplaceBulkItems = new HashMap<>();
    private final Map<String, Class<?>> collectionName2PojoType = new HashMap<>();
    private final ReplaceOptions replaceOptions = new ReplaceOptions();
    private final BulkWriteOptions bulkWriteOptions = new BulkWriteOptions();
    private boolean bulkWrite;

    @Override
    public void init(Conf conf) throws Exception
    {
        MongodbConfig mongodb = conf.getMongodb();
        mongoClient = MongoClients.create(mongodb.getUri());
        if(mongodb.isCustomCodec())
        {
            //todo 先临时用反射的方式获取provider类
            CodecProvider accountDataProvider = (CodecProvider)Class.forName("sothoth.test.ocean.codec.AccountDataProvider").getDeclaredConstructor().newInstance();
            CodecRegistry codecRegistry = CodecRegistries.fromRegistries(
                    CodecRegistries.fromCodecs(new IntegerCodec(), new LongCodec(), new StringCodec()),
                    CodecRegistries.fromProviders(accountDataProvider),
                    MongoClientSettings.getDefaultCodecRegistry());
            database = mongoClient.getDatabase(mongodb.getDatabase()).withCodecRegistry(codecRegistry);
        }
        else
        {
            CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).register(new MapPropertyCodecProvider()).build();
            CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
            database = mongoClient.getDatabase(mongodb.getDatabase()).withCodecRegistry(pojoCodecRegistry);
        }
        bulkWrite = mongodb.isBulkWrite();
        replaceOptions.upsert(true);
        bulkWriteOptions.ordered(false);
    }

    @Override
    public void start(ScheduledExecutorService executorService)
    {
    }

    @Override
    public void shutdown() throws Exception
    {
        mongoClient.close();
    }

    @Override
    public boolean getRecordStatus()
    {
        return false;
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
    public void setNextKey(int tableId, long flushingNextKey)
    {
        Document value = new Document().append("id", tableId).append("key", flushingNextKey);
        database.getCollection(TABLE_IDX).replaceOne(eq("id", tableId), value, new ReplaceOptions().upsert(true));
    }

    @Override
    public boolean isUnAvailable()
    {
        return false;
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
    public <V> V find(String name, String keyName, Object key, Class<V> clazz)
    {
        try
        {
            if (ValueTranslator.isNeedTranslate(clazz))
            {
                Value value = database.getCollection(name, ValueTranslator.translate(clazz)).find(eq(keyName, key)).first();
                if (value == null)
                {
                    return null;
                }
                return (V)value.getValue();
            }
            return database.getCollection(name, clazz).find(eq(keyName, key)).first();
        }
        catch (Exception e)
        {
            Logger.error("[find_error][name={}][key={}][class={}]", name, key, clazz.getSimpleName(), e);
        }
        return null;
    }

    public void put(String tableName, String keyName, Object key, Object value)
    {
        changed.computeIfAbsent(tableName, k -> new HashMap<>()).put(eq(keyName, key), ValueTranslator.translate(key, value));
    }

    public void remove(String name, String keyName, Object key)
    {
        removed.computeIfAbsent(name, k -> new ArrayList<>()).add(eq(keyName, key));
    }

    @Override
    public void flush(boolean stop)
    {
        try
        {
            if (bulkWrite)
            {
                bulkWrite();
            }
            else
            {
                normalWrite();
            }
        }
        catch (Exception e)
        {
            Logger.error("[MongodbOceanDb][flush]", e);
        }
    }

    private void normalWrite()
    {
        // 执行Delete操作
        Map<String, Collection<Bson>> tmpRemoved = removed;
        removed = new HashMap<>();
        tmpRemoved.forEach((name, removed) -> {
            MongoCollection<Document> collection = database.getCollection(name);
            removed.parallelStream().forEach(collection::deleteOne);
        });

        // 执行Upsert操作
        Map<String, Map<Bson, Object>> tmpCache = changed;
        changed = new HashMap<>();
        tmpCache.entrySet().parallelStream().forEach(entry -> {
            Optional<Object> optional = entry.getValue().values().stream().findAny();
            if (optional.isPresent())
            {
                MongoCollection collection = database.getCollection(entry.getKey(), optional.get().getClass());
                entry.getValue().entrySet().parallelStream().forEach(r -> collection.replaceOne(r.getKey(), r.getValue(), new ReplaceOptions().upsert(true)));
            }
        });
    }

    private void bulkWrite()
    {
        if (!removed.isEmpty())
        {
            // 执行Delete操作
            removed.forEach((name, filterBsonItems) -> {
                if (null == filterBsonItems || filterBsonItems.isEmpty())
                {
                    return;
                }
                final List<WriteModel<Document>> bulkOperations = getWriteModels(name);
                filterBsonItems.forEach(filterBson -> {
                    bulkOperations.add(new DeleteOneModel<>(filterBson));
                });
            });

            if (!collectionName2DeleteBulkItems.isEmpty())
            {
                collectionName2DeleteBulkItems.forEach((collectionName, bulkOperations) -> {
                    if (null == bulkOperations || bulkOperations.isEmpty())
                    {
                        return;
                    }
                    MongoCollection<Document> collection = database.getCollection(collectionName);
                    collection.bulkWrite(bulkOperations, bulkWriteOptions);
                    bulkOperations.clear();
                });
            }
            removed.clear();
        }

        if (!changed.isEmpty())
        {
            // 执行Upsert操作
            changed.forEach((name, map) -> {
                if (null == map || map.isEmpty())
                {
                    return;
                }
                final List<WriteModel<?>> bulkOperations = getReplaceWriteModels(name);
                // 批处理替换
                map.forEach((k, v) -> {
                    bulkOperations.add(new ReplaceOneModel<>(k, v, replaceOptions));
                    collectionName2PojoType.putIfAbsent(name, v.getClass());
                });
            });

            if (!collectionName2ReplaceBulkItems.isEmpty())
            {
                collectionName2ReplaceBulkItems.forEach((collectionName, bulkOperations) -> {
                    if (null == bulkOperations || bulkOperations.isEmpty())
                    {
                        return;
                    }

                    Class<?> pojoType = collectionName2PojoType.get(collectionName);
                    if (null == pojoType)
                    {
                        return;
                    }

                    MongoCollection collection = database.getCollection(collectionName, pojoType);
                    collection.bulkWrite(bulkOperations, bulkWriteOptions);
                    bulkOperations.clear();
                });
            }
            changed.clear();
        }
    }

    private List<WriteModel<Document>> getWriteModels(String collectionName)
    {
        List<WriteModel<Document>> bulkOperations = null;
        if (!collectionName2DeleteBulkItems.containsKey(collectionName))
        {
            bulkOperations = new ArrayList<>();
            collectionName2DeleteBulkItems.put(collectionName, bulkOperations);
        }
        else
        {
            bulkOperations = collectionName2DeleteBulkItems.get(collectionName);
        }

        return bulkOperations;
    }

    private List<WriteModel<?>> getReplaceWriteModels(String collectionName)
    {
        List<WriteModel<?>> bulkOperations = null;
        if (!collectionName2ReplaceBulkItems.containsKey(collectionName))
        {
            bulkOperations = new ArrayList<>();
            collectionName2ReplaceBulkItems.put(collectionName, bulkOperations);
        }
        else
        {
            bulkOperations = collectionName2ReplaceBulkItems.get(collectionName);
        }

        return bulkOperations;
    }
}
