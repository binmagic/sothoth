package ocean.db.pagefile;

import common.Conf;
import common.Octets;
import ocean.base.Utils;
import ocean.db.OceanDb;
import ocean.db.meta.Meta;
import ocean.db.meta.MetaTable;
import ocean.util.TableConf;
import org.apache.log4j.Logger;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class FileOceanDb implements OceanDb, TableFilePathGetter
{
    @SuppressWarnings("checkstyle:ConstantName")
    private static final Logger logger = Logger.getLogger("ocean");
    private Conf conf;
    private String dataDir = "db/data/";
    private String fullDataDir = null;
    private String fullDataDir2 = null;
    private File bakDataDir;
    private boolean cleanOldLogsWhenFullBak;
    private int region;
    private final Map<Integer, TableConf> tableConfs;
    private SysTable sysTable;
    private final Map<Integer, HashFile> id2tables;
    private final Map<Integer, HashFile> id2fullTables;
    private final Map<Integer, HashFile> id2fullTables2;
    private final Map<String, HashFile> name2FileTables;
    private DbLogger dbLogger = null;
    private ScheduledExecutorService bakExecutor;
    private boolean needFullBak = false;
    private boolean recordStatus = false;

    public FileOceanDb()
    {
        tableConfs = new HashMap<Integer, TableConf>();
        id2tables = new HashMap<Integer, HashFile>();
        id2fullTables = new HashMap<Integer, HashFile>();
        id2fullTables2 = new HashMap<Integer, HashFile>();
        name2FileTables = new HashMap<String, HashFile>();
    }

    public void init(Conf conf) throws Exception
    {
        this.conf = conf;
        this.dataDir = Utils.normalizeDir(this.conf.getDataDir());
        this.fullDataDir = this.conf.getFullDataDir();
        if (this.fullDataDir != null)
        {
            this.fullDataDir = Utils.normalizeDir(this.fullDataDir);
        }
        this.fullDataDir2 = this.conf.getFullDataDir2();
        if (this.fullDataDir2 != null)
        {
            this.fullDataDir2 = Utils.normalizeDir(this.fullDataDir2);
        }
        this.cleanOldLogsWhenFullBak = conf.isCleanLogsWhenFullBak();
        this.recordStatus = conf.isRecordStatus();
        String bakDir = Utils.normalizeDir(this.conf.getDataBakDir());
        this.bakDataDir = new File(bakDir);
        if (!this.bakDataDir.exists() || !this.bakDataDir.isDirectory())
        {
            throw new RuntimeException("wrong data bak dir:" + bakDir);
        }
        this.bakExecutor = Executors.newSingleThreadScheduledExecutor();
        this.logger.info("init db logger");
        this.dbLogger = new DbLogger(conf, this);
        this.dbLogger.init();
        this.sysTable = new SysTable(conf);
        this.dbLogger.checkLogId(this.sysTable.getLogId());
        this.region = sysTable.getRegion();
        id2tables.put(0, this.sysTable.getHashFile());
        name2FileTables.put(this.sysTable.getName(), this.sysTable.getHashFile());
        initTables(conf);
        this.logger.info(String.format("oceandb %d init success", region));
    }

    public boolean checkNeedTransform() throws Exception
    {
        logger.info("checking need transform...");

        File file = new File(conf.getMetaFile());
        if (!file.exists() || !file.isFile())
        {
            throw new RuntimeException("wrong meta file: " + file.getCanonicalPath());
        }

        Meta newMeta = new Meta(file.getAbsolutePath());

        if (fullDataDir != null)
        {
            File fullMetaFile = new File(fullDataDir, "_meta_");
            if (!fullMetaFile.exists() || !fullMetaFile.isFile())
            {
                throw new RuntimeException("_meta_ not exist in full_data_dir:" + fullDataDir);
            }

            Meta fullMeta = new Meta(fullMetaFile.getAbsolutePath());

            boolean result = true;
            for (MetaTable table : fullMeta.getTables().values())
            {
                MetaTable newTable = newMeta.getTable(table.getTableName());
                if (newTable != null && !table.equals(newTable))
                {
                    logger.info("table in full data dir: " + table.getTableName() + " need transform");
                    result = false;
                }
            }

            if (!result)
            {
                return false;
            }
        }

        if (fullDataDir2 != null)
        {
            File fullMetaFile2 = new File(fullDataDir2, "_meta_");
            if (!fullMetaFile2.exists() || !fullMetaFile2.isFile())
            {
                throw new RuntimeException("_meta_ not exist in full_data_dir2:" + fullDataDir2);
            }

            Meta fullMeta2 = new Meta(fullMetaFile2.getAbsolutePath());

            boolean result = true;
            for (MetaTable table : fullMeta2.getTables().values())
            {
                MetaTable newTable = newMeta.getTable(table.getTableName());
                if (newTable != null && !table.equals(newTable))
                {
                    logger.info("table in full data dir2: " + table.getTableName() + " need transform");
                    result = false;
                }
            }

            if (!result)
            {
                return false;
            }
        }

        File old = new File(dataDir + "_meta_");
        if (old.exists())
        {
            Meta oldMeta = new Meta(old.getAbsolutePath());
            if (oldMeta.checkNeedTransform(newMeta))
            {
                return true;
            }
        }

        if (!Utils.copyFile(file, new File(dataDir), "_meta_", true))
        {
            throw new RuntimeException("copy meta file failed");
        }

        logger.info("db do not transform...");
        return false;
    }

    public boolean transform(String dstDir) throws Exception
    {
        logger.info("transform begin...");

        File dstDirFile = new File(dstDir);
        if (!dstDirFile.exists() || !dstDirFile.isDirectory())
        {
            throw new RuntimeException("wrong transform dst dir: " + dstDirFile.getCanonicalPath());
        }

        File newMetaFile = new File(conf.getMetaFile());
        if (!newMetaFile.exists() || !newMetaFile.isFile())
        {
            throw new RuntimeException("wrong meta file: " + newMetaFile.getCanonicalPath());
        }

        Meta newMeta = new Meta(newMetaFile.getAbsolutePath());
        File old = new File(dataDir + "_meta_");
        if (!old.exists())
        {
            logger.error("old meta not exist.");
            return false;
        }

        Meta oldMeta = new Meta(old.getAbsolutePath());
        if (!oldMeta.checkNeedTransform(newMeta))
        {
            logger.info("db no need transform");
            return false;
        }

        logger.info("do transform...");

        if (!doTransform(oldMeta, newMeta, dstDirFile))
        {
            logger.info("transform failed");
            return false;
        }

        logger.info("copy meta file");
        if (!Utils.copyFile(newMetaFile, dstDirFile, "_meta_", false))
        {
            throw new RuntimeException("copy meta file failed");
        }

        logger.info("transform end");
        return true;
    }

    public void start() throws Exception
    {
        startFullBakTask(conf);
        logger.info("oceandb start success");
    }

    public void shutdown() throws Exception
    {
        this.logger.info("oceandb start shutdown");

        bakExecutor.shutdown();
        while (!bakExecutor.awaitTermination(1, TimeUnit.SECONDS))
        {
            this.logger.info("waiting oceandb shutdown ...");
        }

        this.logger.info("oceandb shutdown success");
    }

    public int getRegion()
    {
        return region;
    }

    public String getDataDir()
    {
        return dataDir;
    }

    public String getFullDataDir()
    {
        return fullDataDir;
    }

    public String getFullDataDir2()
    {
        return fullDataDir2;
    }

    public boolean getRecordStatus()
    {
        return recordStatus;
    }

    public HashFile getFileTable(String name)
    {
        return name2FileTables.get(name);
    }

    public SysTable getSysTable()
    {
        return sysTable;
    }

    public String getTableFilePath(String tableName)
    {
        return dataDir + tableName + ".odata";
    }

    public long getNextKey(int tableId) throws Exception
    {
        final HashFile table = id2tables.get(tableId);
        return table.getNextKey();
    }

    public void setNextKey(int tableId, long nextKey) throws IOException
    {
        final HashFile table = id2tables.get(tableId);
        table.setNextKey(nextKey);
    }

    public long nextKey(int tableId) throws Exception
    {
        final HashFile table = id2tables.get(tableId);
        long next = table.getAndAddNextKey();
        try
        {
            table.flushNextKey();
        }
        catch (Exception e)
        {
            logger.error("flush next key error.", e);
        }

        return (next << 12) + region;
    }

    public Octets find(final int tableId, final Octets key)
    {
        HashFile table = id2tables.get(tableId);
        try
        {
            Octets value = table.find(key);
            if (value != null)
            {
                return value.size() > 0 ? value : null;
            }

            HashFile fullTable = getFullTableFile(tableId);
            if (fullTable != null)
            {
                value = fullTable.find(key);
                if (value != null)
                {
                    return value.size() > 0 ? value : null;
                }
            }

            HashFile fullTable2 = getFullTableFile2(tableId);
            if (fullTable2 != null)
            {
                value = fullTable2.find(key);
                if (value != null)
                {
                    return value.size() > 0 ? value : null;
                }
            }

            return null;

        }
        catch (Exception e)
        {
            logger.error(String.format("table %d find error", tableId), e);
            throw new RuntimeException(String.format("table %d find error", tableId));
        }
    }

    public void put(final int tableId, final Octets key, final Octets value) throws IOException
    {
        HashFile table = id2tables.get(tableId);
        table.put(key, value);
    }

    public void remove(final int tableId, final Octets key) throws IOException
    {
        if (getFullTableFile(tableId) == null && getFullTableFile2(tableId) == null)
        {
            HashFile table = id2tables.get(tableId);
            table.remove(key);
        }
        else
        {
            HashFile table = id2tables.get(tableId);
            table.put(key, new Octets());
        }
    }

    public void flush(boolean stop)
    {
        try
        {
            logger.info("db log begin...");

            dbLogger.log(name2FileTables, sysTable);

            logger.info("db flush table begin...");

            for (HashFile table : id2tables.values())
            {
                table.flush(stop);
            }

            if (stop)
            {
                dbLogger.commitAllLogs();
            }

            logger.info("db flush end");
        }
        catch (Throwable e)
        {
            logger.fatal("fatal error on db flush", e);
            System.exit(3);
        }
    }

    public void checkAndBackup()
    {
        try
        {
            if (dbLogger.checkNeedBackup(needFullBak))
            {
                logger.info("db backup log begin...");

                for (HashFile table : id2tables.values())
                {
                    table.getPageFile().force();
                }

                dbLogger.doBackup();

                logger.info("db backup log end");
            }

            if (needFullBak)
            {
                doFullBak();
                needFullBak = false;

                if (cleanOldLogsWhenFullBak)
                {
                    dbLogger.cleanOldLogs();
                }
            }
        }
        catch (Exception e)
        {
            logger.error("db back up error", e);
        }
    }

    private void initTables(Conf conf) throws Exception
    {
        logger.info("init tables...");

        File file = new File(conf.getMetaFile());
        final org.w3c.dom.Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
        final org.w3c.dom.Element root = doc.getDocumentElement();
        NodeList nodeList = root.getChildNodes();
        for (int i = 0; i < nodeList.getLength(); ++i)
        {
            Node node = nodeList.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE)
            {
                continue;
            }

            if (!node.getNodeName().equalsIgnoreCase("table"))
            {
                continue;
            }

            TableConf tableConf = new TableConf((Element)node);
            if (tableConfs.put(tableConf.id, tableConf) != null)
            {
                throw new RuntimeException("duplicate table : " + tableConf.id);
            }
        }

        for (Map.Entry<Integer, TableConf> entry : tableConfs.entrySet())
        {
            TableConf tableConf = entry.getValue();
            HashFile table = new HashFile(dataDir + tableConf.name + ".odata", tableConf.pageCacheSize, !tableConf.persist.equalsIgnoreCase("file"));
            if (id2tables.put(entry.getKey(), table) != null)
            {
                throw new RuntimeException("duplicated tableid " + entry.getKey());
            }

            if (tableConf.persist.equalsIgnoreCase("file"))
            {
                name2FileTables.put(tableConf.name, table);

                if (fullDataDir != null && new File(fullDataDir + tableConf.name + ".odata").exists())
                {
                    HashFile fullTable = new HashFile(fullDataDir + tableConf.name + ".odata", tableConf.pageCacheSize, false);
                    id2fullTables.put(entry.getKey(), fullTable);
                    if (table.getNextKey() < fullTable.getNextKey())
                    {
                        table.setNextKey(fullTable.getNextKey());
                    }
                }

                if (fullDataDir2 != null && new File(fullDataDir2 + tableConf.name + ".odata").exists())
                {
                    HashFile fullTable = new HashFile(fullDataDir2 + tableConf.name + ".odata", tableConf.pageCacheSize, false);
                    id2fullTables2.put(entry.getKey(), fullTable);
                    if (table.getNextKey() < fullTable.getNextKey())
                    {
                        table.setNextKey(fullTable.getNextKey());
                    }
                }
            }
        }
    }

    private HashFile getFullTableFile(int tableId)
    {
        if (this.fullDataDir == null)
        {
            return null;
        }

        return id2fullTables.get(tableId);
    }

    private HashFile getFullTableFile2(int tableId)
    {
        if (this.fullDataDir2 == null)
        {
            return null;
        }

        return id2fullTables2.get(tableId);
    }

    private void startFullBakTask(Conf conf)
    {
        final int fullBakMonthDay = conf.getFullBakMonthDay();
        final int fullBakWeekDay = conf.getFullBakWeekDay();
        int hour = conf.getFullBakHour();
        Calendar cal = Calendar.getInstance();
        long curTime = cal.getTimeInMillis();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long time = cal.getTimeInMillis();
        long delay = time - curTime;
        if (delay <= 0)
        {
            delay += TimeUnit.DAYS.toMillis(1);
        }
        Runnable task = new FullBakTask(fullBakMonthDay, fullBakWeekDay);
        bakExecutor.scheduleAtFixedRate(task, delay, TimeUnit.DAYS.toMillis(1), TimeUnit.MILLISECONDS);
        logger.info("bak hour is " + hour);
    }

    private boolean doTransform(Meta oldMeta, Meta newMeta, File dstDir) throws Exception
    {
        Map<String, HashFile> tablesToCopy = new HashMap<String, HashFile>();
        for (Map.Entry<String, HashFile> entry : name2FileTables.entrySet())
        {
            MetaTable newTableMeta = newMeta.getTable(entry.getKey());
            MetaTable oldTableMeta = oldMeta.getTable(entry.getKey());
            if (oldTableMeta == null || oldTableMeta.equals(newTableMeta))
            {
                tablesToCopy.put(entry.getKey(), entry.getValue());
                continue;
            }

            if (!oldTableMeta.compatible(newTableMeta))
            {
                logger.error("table " + entry.getKey() + " not compatible!");
                return false;
            }

            logger.info("transform table:" + entry.getKey());
            HashFile dstFile = new HashFile(new File(dstDir, entry.getKey() + ".odata").getAbsolutePath(), PageFile.DEFAULT_CACHE_SIZE, true);
            oldTableMeta.transformTo(entry.getValue(), dstFile, newTableMeta);
        }

        for (Map.Entry<String, HashFile> entry : tablesToCopy.entrySet())
        {
            logger.info("copy table:" + entry.getKey());
            if (!Utils.copyFile(new File(entry.getValue().getPageFile().getPath()), dstDir, entry.getKey() + ".odata", false))
            {
                throw new RuntimeException("copy " + entry.getKey() + " faild");
            }
        }

        return true;
    }

    public boolean doFullBak()
    {
        try
        {
            logger.info("full bak begin...");

            File dataDirFile = new File(bakDataDir,
                    String.format("data_%d_%s", this.dbLogger.getLastLogId(), new SimpleDateFormat("yyyyMMddHHmmss").format(new Date())));
            if (dataDirFile.exists())
            {
                throw new RuntimeException("data dir: " + dataDirFile.getCanonicalPath() + " exist already");
            }

            if (!dataDirFile.mkdir())
            {
                throw new RuntimeException("create data dir: " + dataDirFile.getCanonicalPath() + " failed");
            }

            for (Map.Entry<String, HashFile> entry : name2FileTables.entrySet())
            {
                if (!Utils.copyFile(new File(entry.getValue().getPageFile().getPath()), dataDirFile, entry.getKey() + ".odata", false))
                {
                    throw new RuntimeException("copy " + entry.getKey() + " failed");
                }
            }

            if (!Utils.copyFile(new File(dataDir + "_meta_"), dataDirFile, "_meta_", false))
            {
                throw new RuntimeException("copy _meta_ failed");
            }

            logger.info("full bak end");
            return true;
        }
        catch (Exception e)
        {
            logger.error("do full bak error", e);
        }

        return false;
    }

    /**
     * 这个任务负责定时对needFullBak变量进行标记
     */
    private final class FullBakTask implements Runnable
    {
        FullBakTask(int fullBakMonthDay, int fullBakWeekDay)
        {
            this.fullBakMonthDay = fullBakMonthDay;
            this.fullBakWeekDay = fullBakWeekDay;
        }

        private int fullBakMonthDay = -1;
        private int fullBakWeekDay = -1;

        @Override
        public void run()
        {
            if (fullBakMonthDay < 0 && fullBakWeekDay < 0)
            {
                needFullBak = true;
                return;
            }

            Calendar cal = Calendar.getInstance();
            if (fullBakMonthDay >= 0 && cal.get(Calendar.DAY_OF_MONTH) != fullBakMonthDay)
            {
                return;
            }

            if (fullBakWeekDay >= 0 && cal.get(Calendar.DAY_OF_WEEK) != fullBakWeekDay)
            {
                return;
            }

            needFullBak = true;
        }
    }
}
