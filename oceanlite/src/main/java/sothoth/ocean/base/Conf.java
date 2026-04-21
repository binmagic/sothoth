package sothoth.ocean.base;

import java.util.List;

public class Conf
{
    private int id;
    private int threadNum;
    private int flushPeriod;
    private List<String> oceanDbs;
    private String tablesClassName;
    private PageFileConfig pageFile;
    private MongodbConfig mongodb;
    private String lockOrderUrl;
    private String hotspotUrl;
    private String storageEngine;
    private boolean checkLockOrder;
    private boolean checkDeadLock;
    private int checkDeadLockPeriod;
    private boolean recordStatus;
    private int minFlushInterval;
    private int maxFlushInterval;
    private int flushPressureThreshold;

    public int getId()
    {
        return id;
    }

    public void setId(int id)
    {
        this.id = id;
    }

    public int getThreadNum()
    {
        return threadNum;
    }

    public void setThreadNum(int threadNum)
    {
        this.threadNum = threadNum;
    }

    public int getFlushPeriod()
    {
        return flushPeriod;
    }

    public void setFlushPeriod(int flushPeriod)
    {
        this.flushPeriod = flushPeriod;
    }

    public List<String> getOceanDbs()
    {
        return oceanDbs;
    }

    public void setOceanDbs(List<String> oceanDbs)
    {
        this.oceanDbs = oceanDbs;
    }

    public String getTablesClassName()
    {
        return tablesClassName;
    }

    public void setTablesClassName(String tablesClassName)
    {
        this.tablesClassName = tablesClassName;
    }

    public PageFileConfig getPageFile()
    {
        return pageFile;
    }

    public void setPageFile(PageFileConfig pageFile)
    {
        this.pageFile = pageFile;
    }

    public MongodbConfig getMongodb()
    {
        return mongodb;
    }

    public void setMongodb(MongodbConfig mongodb)
    {
        this.mongodb = mongodb;
    }

    public String getLockOrderUrl()
    {
        return lockOrderUrl;
    }

    public void setLockOrderUrl(String lockOrderUrl)
    {
        this.lockOrderUrl = lockOrderUrl;
    }

    public String getHotspotUrl()
    {
        return hotspotUrl;
    }

    public void setHotspotUrl(String hotspotUrl)
    {
        this.hotspotUrl = hotspotUrl;
    }

    public String getStorageEngine()
    {
        return storageEngine;
    }

    public void setStorageEngine(String storageEngine)
    {
        this.storageEngine = storageEngine;
    }

    public boolean isCheckLockOrder()
    {
        return checkLockOrder;
    }

    public void setCheckLockOrder(boolean checkLockOrder)
    {
        this.checkLockOrder = checkLockOrder;
    }

    public boolean isCheckDeadLock()
    {
        return checkDeadLock;
    }

    public void setCheckDeadLock(boolean checkDeadLock)
    {
        this.checkDeadLock = checkDeadLock;
    }

    public int getCheckDeadLockPeriod()
    {
        return checkDeadLockPeriod;
    }

    public void setCheckDeadLockPeriod(int checkDeadLockPeriod)
    {
        this.checkDeadLockPeriod = checkDeadLockPeriod;
    }

    public boolean isRecordStatus()
    {
        return recordStatus;
    }

    public void setRecordStatus(boolean recordStatus)
    {
        this.recordStatus = recordStatus;
    }

    public int getMinFlushInterval()
    {
        return minFlushInterval;
    }

    public void setMinFlushInterval(int minFlushInterval)
    {
        this.minFlushInterval = minFlushInterval;
    }

    public int getMaxFlushInterval()
    {
        return maxFlushInterval;
    }

    public void setMaxFlushInterval(int maxFlushInterval)
    {
        this.maxFlushInterval = maxFlushInterval;
    }

    public int getFlushPressureThreshold()
    {
        return flushPressureThreshold;
    }

    public void setFlushPressureThreshold(int flushPressureThreshold)
    {
        this.flushPressureThreshold = flushPressureThreshold;
    }
}
