package sothoth.ocean.base;

public class MongodbConfig
{
    private String uri;
    private String database;
    private int maxWriteBatchSize;

    public String getUri()
    {
        return uri;
    }

    public void setUri(String uri)
    {
        this.uri = uri;
    }

    public String getDatabase()
    {
        return database;
    }

    public void setDatabase(String database)
    {
        this.database = database;
    }

    public int getMaxWriteBatchSize()
    {
        return maxWriteBatchSize;
    }

    public void setMaxWriteBatchSize(int maxWriteBatchSize)
    {
        this.maxWriteBatchSize = maxWriteBatchSize;
    }
}
