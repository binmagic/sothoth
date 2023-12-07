package sothoth.ocean.base;

public class MongodbConfig
{
    private String uri;
    private String database;
    private int maxWriteBatchSize;
    private boolean softRemove;
    private int maxFlushFailCount;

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
}
