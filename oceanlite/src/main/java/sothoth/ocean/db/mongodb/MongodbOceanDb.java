package sothoth.ocean.db.mongodb;

import com.alibaba.fastjson.JSONObject;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.DeleteOneModel;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.WriteModel;
import meta.common.logging.Logger;
import org.bson.Document;
import org.bson.codecs.configuration.CodecProvider;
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
import java.util.concurrent.ScheduledExecutorService;

import static com.alibaba.fastjson.serializer.SerializerFeature.WriteNonStringKeyAsString;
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
     * key:集合名字<br> value:所有要替换的文档，key:替换操作的查询filterBson，value:新替换的文档
     */
    private Map<String, Map<Bson, Document>> changed = new HashMap<>();
    private final Map<String, List<WriteModel<Document>>> collectionName2bulkOperations = new HashMap<>();
    private final ReplaceOptions replaceOptions = new ReplaceOptions();
    private boolean bulkWrite;

    @Override
    public void init(Conf conf) throws Exception
    {
        MongodbConfig mongodb = conf.getMongodb();
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).register(new MapPropertyCodecProvider()).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        mongoClient = MongoClients.create(mongodb.getUri());
        database = mongoClient.getDatabase(mongodb.getDatabase()).withCodecRegistry(pojoCodecRegistry);
        bulkWrite = mongodb.isBulkWrite();
        replaceOptions.upsert(true);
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
        try
        {
            Document d = toDocument(ValueTranslator.translate(key, value));
            changed.computeIfAbsent(tableName, k -> new HashMap<>()).put(eq(keyName, key), d);
        }
        catch (Exception e)
        {
            Logger.error("[put_error][name={}][key={}][value={}]", tableName, key, value, e);
        }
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
            MongoCollection<Document> col = database.getCollection(name);
            removed.forEach(col::deleteOne);
        });

        // 执行Upsert操作
        Map<String, Map<Bson, Document>> tmpCache = changed;
        changed = new HashMap<>();
        tmpCache.forEach((name, map) -> {
            MongoCollection<Document> col = database.getCollection(name);
            map.forEach((k, v) -> replaceOne(col, k, v));
        });
    }

    private void bulkWrite()
    {
        Logger.info("[MongodbOceanDB][bulkWrite]---------------flush bulkWrite---------------");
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
                final List<WriteModel<Document>> bulkOperations = getWriteModels(name);
                map.forEach((k, v) -> {
                    v.remove("_id");
                    bulkOperations.add(new ReplaceOneModel<>(k, v, replaceOptions));
                });
            });
            changed.clear();
        }

        if (collectionName2bulkOperations.isEmpty())
        {
            return;
        }
        collectionName2bulkOperations.forEach((collectionName, bulkOperations) -> {
            if (null == bulkOperations || bulkOperations.isEmpty())
            {
                return;
            }
            MongoCollection<Document> collection = database.getCollection(collectionName);
            Logger.info("[MongodbOceanDB][bulkWrite] bulkWrite collectionName=[{}]size=[{}]", collectionName, bulkOperations.size());
            collection.bulkWrite(bulkOperations);
            bulkOperations.clear();
        });
    }

    private List<WriteModel<Document>> getWriteModels(String collectionName)
    {
        List<WriteModel<Document>> bulkOperations = null;
        if (!collectionName2bulkOperations.containsKey(collectionName))
        {
            bulkOperations = new ArrayList<>();
            collectionName2bulkOperations.put(collectionName, bulkOperations);
        }
        else
        {
            bulkOperations = collectionName2bulkOperations.get(collectionName);
        }
        return bulkOperations;
    }

    private void replaceOne(MongoCollection<Document> col, Bson k, Document v)
    {
        try
        {
            v.remove("_id");
            col.replaceOne(k, v, new ReplaceOptions().upsert(true));
        }
        catch (Exception e)
        {
            Logger.error("[MongodbOceanDb][flush][replaceOne]", e);
        }
    }

    private static Document toDocument(Object obj)
    {
        //        if (obj instanceof ValueMap)
        //        {
        //            return new Document(((ValueMap)obj).toValueMap());
        //        }
        //        else
        //        {
        // 如果Map的主键是数字，需要转化成String，否则结果是不合法的JSON串
        return Document.parse(JSONObject.toJSONString(obj, WriteNonStringKeyAsString));
        //        }
    }
}
