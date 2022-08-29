package sothoth.ocean.db.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.result.InsertOneResult;
import meta.common.io.Octets;
import org.bson.codecs.configuration.CodecProvider;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import sothoth.ocean.base.Conf;
import sothoth.ocean.db.OceanDb;

import static com.mongodb.MongoClientSettings.getDefaultCodecRegistry;
import static com.mongodb.client.model.Filters.eq;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

public class MongodbOceanDb implements OceanDb
{
    MongoClient mongoClient;
    MongoDatabase database;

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
        return null;
    }

    @Override
    public <K, V> V find(String name, String keyName, K key, Class<V> clazz)
    {
        try
        {
            System.out.println("MongodbOceanDb find " + name + ":" + key);
            MongoCollection<V> collection = database.getCollection(name, clazz);
            return collection.find(eq(keyName, key)).first();
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public void put(int id, Octets marshalKey, Octets marshalValue)
    {

    }

    @Override
    public <V> void put(String name, V value, Class<V> clazz)
    {
        try
        {
            MongoCollection<V> collection = database.getCollection(name, clazz);
            InsertOneResult result = collection.insertOne(value);
            System.out.println(result);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }

    @Override
    public void remove(int id, Octets marshalKey)
    {

    }

    @Override
    public boolean transform(String arg) throws Exception
    {
        return false;
    }

    @Override
    public boolean checkNeedTransform() throws Exception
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

    }
}
