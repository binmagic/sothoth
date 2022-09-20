package sothoth.ocean.base;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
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
}
