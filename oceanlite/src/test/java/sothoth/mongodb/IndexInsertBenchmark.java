package sothoth.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.InsertManyOptions;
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
 * 检验添加记录时，维护索引的开销。使用的测试数据不包含Id字段，使用单独的变量oceanReKey标记id，并且对oceanReKey建立索引
 * 不加索引的耗时：3724
 * 加索引的耗时：4452
 * 加唯一索引的耗时：6245
 */
public class IndexInsertBenchmark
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
        MongoCollection<TestData> collection = database.getCollection("testNoIndex", TestData.class);
        collection.insertMany(testDataList, new InsertManyOptions().ordered(false));
        System.out.println("不加索引的耗时：" + (System.currentTimeMillis() - start));

        start = System.currentTimeMillis();
        collection = database.getCollection("testIndex", TestData.class);
        collection.createIndex(eq("oceanReKey", 1));
        collection.insertMany(testDataList, new InsertManyOptions().ordered(false));
        System.out.println("加索引的耗时：" + (System.currentTimeMillis() - start));

        start = System.currentTimeMillis();
        collection = database.getCollection("testUniqueIndex", TestData.class);
        collection.createIndex(eq("oceanReKey", 1), new IndexOptions().unique(true));
        collection.insertMany(testDataList, new InsertManyOptions().ordered(false));
        System.out.println("加唯一索引的耗时：" + (System.currentTimeMillis() - start));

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
