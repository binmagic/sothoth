package sothoth.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.BulkWriteOptions;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.InsertManyOptions;
import com.mongodb.client.model.InsertOneModel;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.WriteModel;
import lombok.Getter;
import lombok.Setter;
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
 * 这是Mongodb的性能测试，主要比较三种批量插入数据的时间性能。三种方式如下：
 * 1）使用MongoCollection#bulkWrite()执行多个InsertOneModel
 * 2）使用MongoCollection#insertMany()
 * 3）使用使用MongoCollection#bulkWrite()执行多个ReplaceOneModel，同时指定ReplaceOptions().upsert(true)
 * 三种方式都创建了索引。插入100万条新数据进行测试，三种方式的耗时大约是3：2：13。
 */
public class InsertManyBenchmark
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
        collection.createIndex(eq("oceanReKey", 1), new IndexOptions().unique(true));
        List<WriteModel<TestData>> operations = testDataList.parallelStream().map(InsertOneModel::new).collect(Collectors.toList());
        collection.bulkWrite(operations, new BulkWriteOptions().ordered(false));
        System.out.println("bulkWrite(InsertOneModel)方案耗时：" + (System.currentTimeMillis() - start));

        start = System.currentTimeMillis();
        collection = database.getCollection("testB", TestData.class);
        collection.createIndex(eq("oceanReKey", 1));
        collection.insertMany(testDataList, new InsertManyOptions().ordered(false));
        System.out.println("insertMany()方案耗时：" + (System.currentTimeMillis() - start));

        start = System.currentTimeMillis();
        ReplaceOptions replaceOptions = new ReplaceOptions().upsert(true);
        operations = testDataList.parallelStream().map(e -> new ReplaceOneModel<>(eq("oceanReKey", e.getOceanReKey()), e, replaceOptions)).collect(Collectors.toList());
        collection = database.getCollection("testC", TestData.class);
        collection.createIndex(eq("oceanReKey", 1), new IndexOptions().unique(true));
        collection.bulkWrite(operations, new BulkWriteOptions().ordered(false));
        System.out.println("bulkWrite(ReplaceOneModel)方案耗时：" + (System.currentTimeMillis() - start));

        mongoClient.close();
    }

    @Getter
    @Setter
    private static class TestData
    {
        private int oceanReKey;
        private String value;

        private TestData(int oceanReKey, String value)
        {
            this.oceanReKey = oceanReKey;
            this.value = value;
        }
    }
}
