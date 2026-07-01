package sothoth.ocean.base;

import com.mongodb.MongoClientSettings;

public class MongodbConfig
{
    private String uri;
    private String uri2;
    private String database;
    private String database2;
    private int maxWriteBatchSize;
    private boolean softRemove;
    private int maxFlushFailCount;
    private MongoClientSettings mongoClientSettings;

    public String getUri()
    {
        return uri;
    }

    public void setUri(String uri)
    {
        this.uri = uri;
    }

    public String getUri2()
    {
        return uri2;
    }

    public void setUri2(String uri2)
    {
        this.uri2 = uri2;
    }

    public String getDatabase()
    {
        return database;
    }

    public void setDatabase(String database)
    {
        this.database = database;
    }

    public String getDatabase2()
    {
        return this.database2 == null ? database : database2;
    }

    public void setDatabase2(String database2)
    {
        this.database2 = database2;
    }

    public int getMaxWriteBatchSize()
    {
        return maxWriteBatchSize;
    }

    public void setMaxWriteBatchSize(int maxWriteBatchSize)
    {
        this.maxWriteBatchSize = maxWriteBatchSize;
    }

    public boolean isSoftRemove()
    {
        return softRemove;
    }

    public void setSoftRemove(boolean softRemove)
    {
        this.softRemove = softRemove;
    }

    public int getMaxFlushFailCount()
    {
        return maxFlushFailCount;
    }

    public void setMaxFlushFailCount(int maxFlushFailCount)
    {
        this.maxFlushFailCount = maxFlushFailCount;
    }

    public MongoClientSettings getMongoClientSettings()
    {
        return mongoClientSettings;
    }

    public void setMongoClientSettings(MongoClientSettings mongoClientSettings)
    {
        this.mongoClientSettings = mongoClientSettings;
    }
}
