package sothoth.ocean.base;

public class PageFileConfig
{
    private boolean autoMerge;
    private int backupLogTime;
    private int backupLogSize;
    private int backupPeriod;
    private boolean cleanLogsWhenFullBak = true;
    private String dataDir;
    private String dataBakDir;
    private int backupTaskPeriod;
    private int fullBakHour;
    private int fullBakWeekDay = -1;
    private int fullBakMonthDay = -1;
    private String fullDataDir;
    private String fullDataDir2;
    private String logCfgPath;
    private String lockOrderFile;
    private String logDir;
    private boolean recordStatus;
    private String metaFile;

    public boolean isAutoMerge()
    {
        return autoMerge;
    }

    public void setAutoMerge(boolean autoMerge)
    {
        this.autoMerge = autoMerge;
    }

    public int getBackupLogTime()
    {
        return backupLogTime;
    }

    public void setBackupLogTime(int backupLogTime)
    {
        this.backupLogTime = backupLogTime;
    }

    public int getBackupLogSize()
    {
        return backupLogSize;
    }

    public void setBackupLogSize(int backupLogSize)
    {
        this.backupLogSize = backupLogSize;
    }

    public int getBackupPeriod()
    {
        return backupPeriod;
    }

    public void setBackupPeriod(int backupPeriod)
    {
        this.backupPeriod = backupPeriod;
    }

    public boolean isCleanLogsWhenFullBak()
    {
        return cleanLogsWhenFullBak;
    }

    public void setCleanLogsWhenFullBak(boolean cleanLogsWhenFullBak)
    {
        this.cleanLogsWhenFullBak = cleanLogsWhenFullBak;
    }

    public String getDataDir()
    {
        return dataDir;
    }

    public void setDataDir(String dataDir)
    {
        this.dataDir = dataDir;
    }

    public String getDataBakDir()
    {
        return dataBakDir;
    }

    public void setDataBakDir(String dataBakDir)
    {
        this.dataBakDir = dataBakDir;
    }

    public int getBackupTaskPeriod()
    {
        return backupTaskPeriod;
    }

    public void setBackupTaskPeriod(int backupTaskPeriod)
    {
        this.backupTaskPeriod = backupTaskPeriod;
    }

    public int getFullBakHour()
    {
        return fullBakHour;
    }

    public void setFullBakHour(int fullBakHour)
    {
        this.fullBakHour = fullBakHour;
    }

    public int getFullBakWeekDay()
    {
        return fullBakWeekDay;
    }

    public void setFullBakWeekDay(int fullBakWeekDay)
    {
        this.fullBakWeekDay = fullBakWeekDay;
    }

    public int getFullBakMonthDay()
    {
        return fullBakMonthDay;
    }

    public void setFullBakMonthDay(int fullBakMonthDay)
    {
        this.fullBakMonthDay = fullBakMonthDay;
    }

    public String getFullDataDir()
    {
        return fullDataDir;
    }

    public void setFullDataDir(String fullDataDir)
    {
        this.fullDataDir = fullDataDir;
    }

    public String getFullDataDir2()
    {
        return fullDataDir2;
    }

    public void setFullDataDir2(String fullDataDir2)
    {
        this.fullDataDir2 = fullDataDir2;
    }

    public String getLogCfgPath()
    {
        return logCfgPath;
    }

    public void setLogCfgPath(String logCfgPath)
    {
        this.logCfgPath = logCfgPath;
    }

    public String getLockOrderFile()
    {
        return lockOrderFile;
    }

    public void setLockOrderFile(String lockOrderFile)
    {
        this.lockOrderFile = lockOrderFile;
    }

    public String getLogDir()
    {
        return logDir;
    }

    public void setLogDir(String logDir)
    {
        this.logDir = logDir;
    }

    public boolean isRecordStatus()
    {
        return recordStatus;
    }

    public void setRecordStatus(boolean recordStatus)
    {
        this.recordStatus = recordStatus;
    }

    public String getMetaFile()
    {
        return metaFile;
    }

    public void setMetaFile(String metaFile)
    {
        this.metaFile = metaFile;
    }
}
