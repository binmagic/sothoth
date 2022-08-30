package sothoth.ocean.db.mongodb;

import com.alibaba.fastjson.JSONObject;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.UpdateOptions;
import meta.common.io.Octets;
import org.bson.BsonDocument;
import org.bson.Document;
import org.bson.codecs.configuration.CodecProvider;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import org.bson.conversions.Bson;
import sothoth.ocean.base.Conf;
import sothoth.ocean.db.OceanDb;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import static com.mongodb.MongoClientSettings.getDefaultCodecRegistry;
import static com.mongodb.client.model.Filters.eq;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

public class MongodbOceanDb implements OceanDb
{
    MongoClient mongoClient;
    MongoDatabase database;
    private Map<String, Collection<Bson>> removed = new HashMap<>();
    private Map<String, Map<Bson, Document>> changed = new HashMap<>();

    @Override
    public void init(Conf conf) throws Exception
    {
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        String uri = "mongodb://localhost/";
        mongoClient = MongoClients.create(uri);
        database = mongoClient.getDatabase("sample").withCodecRegistry(pojoCodecRegistry);
    }

    @Override
    public void start() throws Exception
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
    public long getNextKey(int id) throws Exception
    {
        return 0;
    }

    @Override
    public void setNextKey(int id, long flushingNextKey) throws Exception
    {

    }

    @Override
    public Octets find(int id, Octets marshalKey)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public <K, V> V find(String name, String keyName, K key, Class<V> clazz)
    {
        return database.getCollection(name, clazz).find(eq(keyName, key)).first();
    }

    @Override
    public void put(int id, Octets marshalKey, Octets marshalValue)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void put(String name, String keyName, Object key, Object value)
    {
        changed.computeIfAbsent(name, k -> new HashMap<>()).put(eq(keyName, key), Document.parse(JSONObject.toJSONString(value)));
    }

    @Override
    public void remove(int id, Octets marshalKey)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void remove(String name, String keyName, Object key)
    {
        removed.computeIfAbsent(name, k -> new ArrayList<>()).add(eq(keyName, key));
    }

    @Override
    public boolean transform(String arg)
    {
        return false;
    }

    @Override
    public boolean checkNeedTransform()
    {
        return false;
    }

    @Override
    public boolean isSupportBackup()
    {
        return false;
    }

    @Override
    public void checkAndBackup()
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void flush(boolean stop)
    {
        try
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
                map.forEach((k, v) -> {
                    Bson operation = new BsonDocument().append("$set", v.toBsonDocument());
                    col.updateOne(k, operation, new UpdateOptions().upsert(true));
                });
            });
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }
}
