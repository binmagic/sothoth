package sothoth.ocean.db.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.BulkWriteOptions;
import com.mongodb.client.model.DeleteOneModel;
import com.mongodb.client.model.InsertManyOptions;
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
import sothoth.ocean.tablemodel.Record;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.stream.Collectors;

import static com.mongodb.MongoClientSettings.getDefaultCodecRegistry;
import static com.mongodb.client.model.Filters.eq;
import static org.bson.codecs.configuration.CodecRegistries.fromCodecs;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

public class MongodbOceanDb implements OceanDb
{
    private static final String TABLE_IDX = "tableIdx";
    private MongoClient mongoClient;
    private MongoDatabase database;
    private Map<String, List<Object>> notExists = new HashMap<>();
    /**
     * key:集合名字<br> value:所有要删除文档的filterBson集合
     */
    private Map<String, Collection<Bson>> removed = new HashMap<>();
    /**
     * key:集合名字<br> value:所有要替换的文档
     */
    private Map<String, List<ChangedRecord>> changed = new HashMap<>();
    private Map<String, Class<?>> tableClassMap = new HashMap<>();

    @Override
    public void init(Conf conf) throws Exception
    {
        MongodbConfig mongodb = conf.getMongodb();
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).register(new MapPropertyCodecProvider()).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(fromCodecs(new NumberStringCodec()), getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        mongoClient = MongoClients.create(mongodb.getUri());
        database = mongoClient.getDatabase(mongodb.getDatabase()).withCodecRegistry(pojoCodecRegistry);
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
    public <K, V> V find(String name, String keyName, K key, Class<V> clazz)
    {
        try
        {
            if (ValueTranslator.isNeedTranslate(clazz))
            {
                Class<? extends Value<?, ?>> valueClass = ValueTranslator.translateClass(key.getClass(), clazz);
                assert valueClass != null;
                Value<?, ?> value = database.getCollection(name, valueClass).find(eq(keyName, key)).first();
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

    public void put(String tableName, String keyName, Object key, Object value, Record.DbState dbState)
    {
        Object translatedValue = ValueTranslator.translateValue(key, value);
        if (dbState == Record.DbState.NOT_EXIST)
        {
            notExists.computeIfAbsent(tableName, k -> new LinkedList<>()).add(translatedValue);
        }
        else
        {
            changed.computeIfAbsent(tableName, k -> new LinkedList<>()).add(new ChangedRecord(eq(keyName, key), translatedValue, dbState));
        }
        tableClassMap.computeIfAbsent(tableName, k -> translatedValue.getClass());
    }

    public void remove(String tableName, String keyName, Object key)
    {
        removed.computeIfAbsent(tableName, k -> new LinkedList<>()).add(eq(keyName, key));
    }

    @Override
    public void flush(boolean stop)
    {
        try
        {
            final Map<String, Collection<Bson>> tmpRemoved = removed;
            removed = new HashMap<>();
            final Map<String, List<Object>> tmpNotExists = notExists;
            notExists = new HashMap<>();
            final Map<String, List<ChangedRecord>> tmpCache = changed;
            changed = new HashMap<>();

            flushRemoved(tmpRemoved);
            flushNotExist(tmpNotExists);
            flushChanged(tmpCache);
        }
        catch (Exception e)
        {
            Logger.error("[MongodbOceanDb][flush]", e);
        }
    }

    private void flushRemoved(Map<String, Collection<Bson>> tmpCache)
    {
        // 并发执行BulkDelete操作
        tmpCache.entrySet().parallelStream().forEach(entry -> {
            String tableName = entry.getKey();
            List operations = entry.getValue().parallelStream().map(bson -> new DeleteOneModel<Document>(bson)).collect(Collectors.toList());
            database.getCollection(tableName).bulkWrite(operations, new BulkWriteOptions().ordered(false));
        });
    }

    private void flushNotExist(Map<String, List<Object>> tmpCache)
    {
        // 执行Insert操作
        tmpCache.entrySet().parallelStream().forEach(entry -> {
            String tableName = entry.getKey();
            MongoCollection collection = database.getCollection(tableName, tableClassMap.get(tableName));
            collection.insertMany(entry.getValue(), new InsertManyOptions().ordered(false));
        });
    }

    private void flushChanged(Map<String, List<ChangedRecord>> tmpCache)
    {
        // 执行Upsert操作
        tmpCache.entrySet().parallelStream().forEach(entry -> {
            String tableName = entry.getKey();
            List operations = entry.getValue().parallelStream().map(this::toReplaceModel).collect(Collectors.toList());
            database.getCollection(tableName, tableClassMap.get(tableName)).bulkWrite(operations, new BulkWriteOptions().ordered(false));
        });
    }

    private WriteModel<?> toReplaceModel(ChangedRecord cr)
    {
        return new ReplaceOneModel<>(cr.filterBson, cr.value, cr.replaceOptions());
    }
}
