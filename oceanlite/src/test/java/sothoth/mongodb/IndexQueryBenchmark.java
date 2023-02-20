package sothoth.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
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
 * 对使用主键的查询和使用自定义索引的查询进行比较分析
 */
public class IndexQueryBenchmark
{
    public static void main(String[] args)
    {
        String mongodbUri = "mongodb://localhost/";
        String databaseName = "benchmark";
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        MongoClient mongoClient = MongoClients.create(mongodbUri);
        MongoDatabase database = mongoClient.getDatabase(databaseName).withCodecRegistry(pojoCodecRegistry);

        // 创建两组测试数据，一组使用Id，一组使用索引，把两组数据都存入数据库
        final List<IdData> idDataList = IntStream.rangeClosed(1, 1_000_000).mapToObj(i -> new IdData(i, "value")).collect(Collectors.toList());
        MongoCollection<IdData> collection1 = database.getCollection("idData", IdData.class);
        long start = System.currentTimeMillis();
        collection1.insertMany(idDataList, new InsertManyOptions().ordered(false));
        System.out.println("插入IdData的耗时：" + (System.currentTimeMillis() - start));

        final List<IndexData> indexDataList = IntStream.rangeClosed(1, 1_000_000).mapToObj(i -> new IndexData(i, "value")).collect(Collectors.toList());
        MongoCollection<IndexData> collection2 = database.getCollection("indexData", IndexData.class);
        collection2.createIndex(eq("oceanReKey", 1));
        start = System.currentTimeMillis();
        collection2.insertMany(indexDataList, new InsertManyOptions().ordered(false));
        System.out.println("插入IndexData的耗时：" + (System.currentTimeMillis() - start));

        mongoClient.close();
    }

    @Getter
    @Setter
    private static class IdData
    {
        private int id;
        private String value;

        private IdData(int id, String value)
        {
            this.id = id;
            this.value = value;
        }
    }

    @Getter
    @Setter
    private static class IndexData
    {
        private int oceanReKey;
        private String value;

        private IndexData(int oceanReKey, String value)
        {
            this.oceanReKey = oceanReKey;
            this.value = value;
        }
    }
}
