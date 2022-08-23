package common;

import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;

public class Conf
{
    private int id;
    private int threadNum;
    private String logCfgPath;
    private String lockOrderFile;
    private String dataDir;
    private String fullDataDir;
    private String fullDataDir2;
    private int flushPeriod;
    private String metaFile;
    private String dataBakDir;
    private int fullBakHour;
    private int fullBakWeekDay = -1;
    private int fullBakMonthDay = -1;
    private String logDir;
    private int backupLogTime;
    private int backupLogSize;
    private int backupPeriod;
    private boolean autoMerge;
    private boolean cleanLogsWhenFullBak = true;
    private boolean recordStatus;
    private String tablesClassName;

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

    public String getDataDir()
    {
        return dataDir;
    }

    public void setDataDir(String dataDir)
    {
        this.dataDir = dataDir;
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

    public int getFlushPeriod()
    {
        return flushPeriod;
    }

    public void setFlushPeriod(int flushPeriod)
    {
        this.flushPeriod = flushPeriod;
    }

    public String getMetaFile()
    {
        return metaFile;
    }

    public void setMetaFile(String metaFile)
    {
        this.metaFile = metaFile;
    }

    public String getDataBakDir()
    {
        return dataBakDir;
    }

    public void setDataBakDir(String dataBakDir)
    {
        this.dataBakDir = dataBakDir;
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

    public String getLogDir()
    {
        return logDir;
    }

    public void setLogDir(String logDir)
    {
        this.logDir = logDir;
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

    public boolean isAutoMerge()
    {
        return autoMerge;
    }

    public void setAutoMerge(boolean autoMerge)
    {
        this.autoMerge = autoMerge;
    }

    public boolean isCleanLogsWhenFullBak()
    {
        return cleanLogsWhenFullBak;
    }

    public void setCleanLogsWhenFullBak(boolean cleanLogsWhenFullBak)
    {
        this.cleanLogsWhenFullBak = cleanLogsWhenFullBak;
    }

    public boolean isRecordStatus()
    {
        return recordStatus;
    }

    public void setRecordStatus(boolean recordStatus)
    {
        this.recordStatus = recordStatus;
    }

    public String getTablesClassName()
    {
        return tablesClassName;
    }

    public void setTablesClassName(String tablesClassName)
    {
        this.tablesClassName = tablesClassName;
    }

    public static void main(String[] args) throws IOException
    {
        InputStream is = Conf.class.getClassLoader().getResourceAsStream("config.yaml");
        Yaml yaml = new Yaml();
        Conf config = yaml.loadAs(is, Conf.class);
        System.out.println(config.getBackupLogSize());
        is.close();
    }
}
