package sothoth.test.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.BulkWriteOptions;
import com.mongodb.client.model.InsertManyOptions;
import com.mongodb.client.model.InsertOneModel;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.WriteModel;
import org.bson.codecs.configuration.CodecProvider;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.mongodb.MongoClientSettings.getDefaultCodecRegistry;
import static com.mongodb.client.model.Filters.eq;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

/**
 * 1:1:5
 */
public class Benchmark
{
    public static void main(String[] args)
    {
        String mongodbUri = "mongodb://localhost/";
        String databaseName = "benchmark";
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        MongoClient mongoClient = MongoClients.create(mongodbUri);
        MongoDatabase database = mongoClient.getDatabase(databaseName).withCodecRegistry(pojoCodecRegistry);

        List<TestData> testDataList = IntStream.rangeClosed(1, 1_000_000).mapToObj(i -> new TestData(i, "value")).collect(Collectors.toList());

        long start = System.currentTimeMillis();
        MongoCollection<TestData> collection = database.getCollection("testA", TestData.class);
        List<WriteModel<TestData>> operations = testDataList.parallelStream().map(InsertOneModel::new).collect(Collectors.toList());
        collection.bulkWrite(operations, new BulkWriteOptions().ordered(false));
        System.out.println(System.currentTimeMillis() - start);

        start = System.currentTimeMillis();
        collection = database.getCollection("testB", TestData.class);
        collection.insertMany(testDataList, new InsertManyOptions().ordered(false));
        System.out.println(System.currentTimeMillis() - start);

        start = System.currentTimeMillis();
        ReplaceOptions replaceOptions = new ReplaceOptions().upsert(true);
        operations = testDataList.parallelStream().map(e -> new ReplaceOneModel<>(eq("_id", e.getId()), e, replaceOptions)).collect(Collectors.toList());
        collection = database.getCollection("testC", TestData.class);
        collection.bulkWrite(operations, new BulkWriteOptions().ordered(false));
        System.out.println(System.currentTimeMillis() - start);

        mongoClient.close();
    }
}
