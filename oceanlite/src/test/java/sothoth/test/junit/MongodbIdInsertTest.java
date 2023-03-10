package sothoth.test.junit;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.InsertOneModel;
import com.mongodb.client.model.WriteModel;
import org.bson.Document;
import org.bson.codecs.configuration.CodecProvider;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import org.bson.types.ObjectId;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static com.mongodb.MongoClientSettings.getDefaultCodecRegistry;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

/**
 * 插入性能测试，比较使用默认_id类型、long类型_id和自定义唯一索引的主键字段：<br> 插入100万个文档，<br>
 * 1.使用Mongodb默认的_id类型，78206毫秒，批量插入是5096毫秒。<br>
 * 2.自定义主键，并设置唯一索引，long类型，92030毫秒，批量插入是8891毫秒。<br>
 * 3.使用自定义的_id类型，long类型的_id字段，77833毫秒，批量插入是5081。<br>
 */
public class MongodbIdInsertTest
{
    /**
     * 使用Mongodb默认的_id类型
     */
    public static class Player
    {
        private ObjectId id = new ObjectId();
        private String playerName;
        private long exp;
        private int level;

        public ObjectId getId()
        {
            return id;
        }

        public void setId(ObjectId id)
        {
            this.id = id;
        }

        public String getPlayerName()
        {
            return playerName;
        }

        public void setPlayerName(String playerName)
        {
            this.playerName = playerName;
        }

        public long getExp()
        {
            return exp;
        }

        public void setExp(long exp)
        {
            this.exp = exp;
        }

        public int getLevel()
        {
            return level;
        }

        public void setLevel(int level)
        {
            this.level = level;
        }
    }

    /**
     * 自定义主键，并设置唯一索引
     */
    public static class Player02
    {
        /**
         * 主键
         */
        private long playerGuid;
        private String playerName;
        private long exp;
        private int level;

        public long getPlayerGuid()
        {
            return playerGuid;
        }

        public void setPlayerGuid(long playerGuid)
        {
            this.playerGuid = playerGuid;
        }

        public String getPlayerName()
        {
            return playerName;
        }

        public void setPlayerName(String playerName)
        {
            this.playerName = playerName;
        }

        public long getExp()
        {
            return exp;
        }

        public void setExp(long exp)
        {
            this.exp = exp;
        }

        public int getLevel()
        {
            return level;
        }

        public void setLevel(int level)
        {
            this.level = level;
        }
    }

    /**
     * 使用自定义的_id类型，long类型的_id字段
     */
    public static class Player03
    {
        private long id;
        private String playerName;
        private long exp;
        private int level;

        public long getId()
        {
            return id;
        }

        public void setId(long id)
        {
            this.id = id;
        }

        public String getPlayerName()
        {
            return playerName;
        }

        public void setPlayerName(String playerName)
        {
            this.playerName = playerName;
        }

        public long getExp()
        {
            return exp;
        }

        public void setExp(long exp)
        {
            this.exp = exp;
        }

        public int getLevel()
        {
            return level;
        }

        public void setLevel(int level)
        {
            this.level = level;
        }
    }

    private MongoClient mongoClient;

    @Before
    public void init()
    {
        String uri = "mongodb://localhost:27017";
        mongoClient = MongoClients.create(uri);
    }

    @Test
    public void mongoidInsertTest()
    {
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        MongoDatabase database = mongoClient.getDatabase("test_mongoid_insert").withCodecRegistry(pojoCodecRegistry);
        MongoCollection<Player> coll = database.getCollection("players", Player.class);

        long start = System.currentTimeMillis();
        for (int i = 0; i < 100_0000; i++)
        {
            Player player = new Player();
            player.setPlayerName("player" + i);
            player.setExp(i);
            player.setLevel(i);
            coll.insertOne(player);
        }
        //78206
        System.out.println("costMs=" + (System.currentTimeMillis() - start));
    }

    @Test
    public void mongoidInsertTest02()
    {
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        MongoDatabase database = mongoClient.getDatabase("test_mongoid_insert").withCodecRegistry(pojoCodecRegistry);
        MongoCollection<Player02> coll = database.getCollection("players02", Player02.class);

        Document index = new Document("playerGuid", 1);
        // 设置索引名字、唯一索引
        IndexOptions indexOptions = new IndexOptions().name("idx_playerGuid").unique(true);
        coll.createIndex(index, indexOptions);

        long start = System.currentTimeMillis();
        for (int i = 0; i < 100_0000; i++)
        {
            Player02 player = new Player02();
            player.setPlayerGuid(i);
            player.setPlayerName("player" + i);
            player.setExp(i);
            player.setLevel(i);
            coll.insertOne(player);
        }
        //92030
        System.out.println("costMs=" + (System.currentTimeMillis() - start));
    }

    @Test
    public void mongoidInsertTest03()
    {
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        MongoDatabase database = mongoClient.getDatabase("test_mongoid_insert").withCodecRegistry(pojoCodecRegistry);
        MongoCollection<Player03> coll = database.getCollection("players03", Player03.class);

        long start = System.currentTimeMillis();
        for (int i = 0; i < 100_0000; i++)
        {
            Player03 player = new Player03();
            player.setId(i);
            player.setPlayerName("player" + i);
            player.setExp(i);
            player.setLevel(i);
            coll.insertOne(player);
        }
        //77833
        System.out.println("costMs=" + (System.currentTimeMillis() - start));
    }

    @Test
    public void mongoidBulkInsertTest01()
    {
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        MongoDatabase database = mongoClient.getDatabase("test_mongoid_insert").withCodecRegistry(pojoCodecRegistry);
        MongoCollection<Player> coll = database.getCollection("players", Player.class);

        List<WriteModel<Player>> bulk = new ArrayList<>();
        long start = System.currentTimeMillis();
        for (int i = 0; i < 100_0000; i++)
        {
            Player player = new Player();
            player.setPlayerName("player" + i);
            player.setExp(i);
            player.setLevel(i);
            bulk.add(new InsertOneModel<>(player));
        }
        coll.bulkWrite(bulk);
        //5096
        System.out.println("costMs=" + (System.currentTimeMillis() - start));
    }

    @Test
    public void mongoidBulkInsertTest02()
    {
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        MongoDatabase database = mongoClient.getDatabase("test_mongoid_insert").withCodecRegistry(pojoCodecRegistry);
        MongoCollection<Player02> coll = database.getCollection("players02", Player02.class);

        Document index = new Document("playerGuid", 1);
        // 设置索引名字、唯一索引
        IndexOptions indexOptions = new IndexOptions().name("idx_playerGuid").unique(true);
        coll.createIndex(index, indexOptions);

        List<WriteModel<Player02>> bulk = new ArrayList<>();
        long start = System.currentTimeMillis();
        for (int i = 0; i < 100_0000; i++)
        {
            Player02 player = new Player02();
            player.setPlayerGuid(i);
            player.setPlayerName("player" + i);
            player.setExp(i);
            player.setLevel(i);
            bulk.add(new InsertOneModel<>(player));
        }
        coll.bulkWrite(bulk);
        //8891
        System.out.println("costMs=" + (System.currentTimeMillis() - start));
    }

    @Test
    public void mongoidBulkInsertTest03()
    {
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        MongoDatabase database = mongoClient.getDatabase("test_mongoid_insert").withCodecRegistry(pojoCodecRegistry);
        MongoCollection<Player03> coll = database.getCollection("players03", Player03.class);

        List<WriteModel<Player03>> bulk = new ArrayList<>();
        long start = System.currentTimeMillis();
        for (int i = 0; i < 100_0000; i++)
        {
            Player03 player = new Player03();
            player.setId(i);
            player.setPlayerName("player" + i);
            player.setExp(i);
            player.setLevel(i);
            bulk.add(new InsertOneModel<>(player));
        }
        coll.bulkWrite(bulk);
        //5081
        System.out.println("costMs=" + (System.currentTimeMillis() - start));
    }

    @After
    public void testOver()
    {
        if (null == mongoClient)
        {
            return;
        }
        mongoClient.close();
    }
}
