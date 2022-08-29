package sothoth.ocean.base;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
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
    private String oceanDB;
}
