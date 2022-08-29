package sothoth.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import meta.common.io.Octets;
import org.bson.codecs.configuration.CodecProvider;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;

import java.util.List;

import static com.mongodb.MongoClientSettings.getDefaultCodecRegistry;
import static com.mongodb.client.model.Filters.eq;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

public class QuickStartPojoExample
{
    public static void main(String[] args)
    {
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));
        String uri = "mongodb://localhost/";
        try (MongoClient mongoClient = MongoClients.create(uri))
        {
            MongoDatabase database = mongoClient.getDatabase("sample").withCodecRegistry(pojoCodecRegistry);
            testPut(database);
            testFind(database);
        }
    }

    private static void testPut(MongoDatabase database)
    {
        Movie movie = new Movie();
        movie.setTitle("Hello");
        movie.setPlot("Back to the Future");
        movie.setGenres(List.of("Tina", "Nicole"));
        put(database, movie, Movie.class);
    }

    private static <T> void put(MongoDatabase database, T value, Class<T> clazz)
    {
        MongoCollection<T> collection = database.getCollection("movies", clazz);
        collection.insertOne(value);
    }

    private static void testFind(MongoDatabase database)
    {
        Movie result = find(database, "Hello", Movie.class);
        System.out.println(result);
    }

    private static <T> T find(MongoDatabase database, String key, Class<T> clazz)
    {
        MongoCollection<T> collection = database.getCollection("movies", clazz);
        return collection.find(eq("title", key)).first();
    }
}
