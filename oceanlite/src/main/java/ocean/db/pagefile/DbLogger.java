package ocean.db.pagefile;

import common.Conf;
import ocean.base.Utils;
import ocean.util.BufferedFileChannelReader;
import ocean.util.BufferedFileChannelWriter;
import org.apache.log4j.Logger;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public final class DbLogger
{
    @SuppressWarnings("checkstyle:ConstantName")
    private static final Logger logger = Logger.getLogger("ocean");
    public static final String LOG_FILE_NAME = "ocean.olog";

    private static final int ST_NORMAL = 0;
    private static final int ST_LOGGING = 1;
    private static final int ST_LOGGED = 2;

    private static final int FRAME_MAGIC = 0xdd;
    private static final int LOGED_MAGIC = 0xee;
    private static final int COMMIT_MAGIC = 0xff;

    private final String dir;
    private final int backupLogTimes;
    private final long backupFileSize;
    private final long backupPeriod;
    private final boolean autoMerge;

    private RandomAccessFile randomAccessFile;
    private FileChannel fileChannel;
    private BufferedFileChannelWriter writer;

    private long startLogId;
    private long nextLogId;
    private long lastBackupTime;

    private final ArrayList<Long> commitMagicPosList = new ArrayList<>();
    private TableFilePathGetter tableFilePathGetter;

    public DbLogger(Conf conf, TableFilePathGetter tableFilePathGetter) throws Exception
    {
        this.dir = Utils.normalizeDir(conf.getLogDir());
        this.backupLogTimes = conf.getBackupLogTime();
        this.backupFileSize = (long)conf.getBackupLogSize() * 1024L * 1024L;
        this.backupPeriod = conf.getBackupPeriod() * 1000L;
        this.autoMerge = conf.isAutoMerge();
        if (this.backupLogTimes <= 0 && this.backupFileSize <= 0 && this.backupPeriod <= 0)
        {
            throw new RuntimeException("wrong log backup config");
        }
        lastBackupTime = System.currentTimeMillis();
        this.tableFilePathGetter = tableFilePathGetter;
    }

    void init() throws Exception
    {
        File file = new File(dir + LOG_FILE_NAME);
        if (file.exists())
        {
            checkLogFile(file);
        }
        else
        {
            file.getParentFile().mkdirs();
            randomAccessFile = new RandomAccessFile(file, "rw");
            fileChannel = randomAccessFile.getChannel();
        }

        fileChannel.position(fileChannel.size());
        writer = BufferedFileChannelWriter.wrap(fileChannel);
    }

    void checkLogId(long logId)
    {
        if (startLogId == 0)
        {
            startLogId = logId + 1;
            nextLogId = logId + 1;
            return;
        }

        if (nextLogId != (logId + 1))
        {
            throw new RuntimeException(String.format("logId %d not match logId in SysTable %d", nextLogId - 1, logId));
        }
    }

    long getLastLogId()
    {
        return nextLogId - 1;
    }

    boolean log(Map<String, HashFile> tables, SysTable sysTable) throws Exception
    {
        Map<String, Map<Long, Page>> tablePages = new HashMap<String, Map<Long, Page>>();
        for (Map.Entry<String, HashFile> entry : tables.entrySet())
        {
            Map<Long, Page> pages = entry.getValue().getPageFile().getDirtyPages();
            if (pages.isEmpty())
            {
                continue;
            }

            tablePages.put(entry.getKey(), pages);
        }

        if (tablePages.isEmpty())
        {
            return false;
        }

        sysTable.setLogId(nextLogId);
        tablePages.put(sysTable.getName(), sysTable.getHashFile().getPageFile().getDirtyPages());

        LogFrameInfo logFrame = new LogFrameInfo();
        logFrame.tablePages = tablePages;
        logFrame.logId = nextLogId++;
        logFrame.logTime = System.currentTimeMillis();
        logFrame.write(writer);
        commitMagicPosList.add(writer.position());
        writer.write(0);
        writer.flush();
        return true;
    }

    boolean checkNeedBackup(boolean needFullBak) throws IOException
    {
        boolean backup = needFullBak;
        if (!backup && backupLogTimes > 0 && (nextLogId - startLogId) >= backupLogTimes)
        {
            backup = true;
        }

        if (!backup && backupFileSize > 0 && fileChannel.size() >= backupFileSize)
        {
            backup = true;
        }

        long curTime = System.currentTimeMillis();
        if (!backup && backupPeriod > 0 && (curTime - lastBackupTime) >= backupPeriod)
        {
            backup = true;
        }

        return backup;
    }

    void doBackup() throws IOException
    {
        commitAllLogs();

        randomAccessFile.close();
        randomAccessFile = null;
        fileChannel = null;
        writer = null;

        final SimpleDateFormat dateformat = new SimpleDateFormat("yyyyMMddHHmmss");
        final String fileName = String.format("ocean.%s.%d-%d.olog", dateformat.format(new Date()), startLogId, nextLogId - 1);
        final File logFile = new File(dir + LOG_FILE_NAME);
        final File backLogFile = new File(dir + fileName);

        if (autoMerge)
        {
            try
            {
                mergeLog(logFile, backLogFile);
                if (logFile.delete())
                {
                    startLogId = nextLogId;
                }
                else
                {
                    logger.error("delete log file failed.");
                }
            }
            catch (Exception e)
            {
                logger.error("merge log file failed.", e);
            }
        }
        else
        {
            if (logFile.renameTo(backLogFile))
            {
                startLogId = nextLogId;
            }
            else
            {
                logger.error("rename log file failed");
            }
        }

        randomAccessFile = new RandomAccessFile(new File(dir + LOG_FILE_NAME), "rw");
        fileChannel = randomAccessFile.getChannel();
        fileChannel.position(fileChannel.size());
        writer = BufferedFileChannelWriter.wrap(fileChannel);
        lastBackupTime = System.currentTimeMillis();
    }

    void commitAllLogs() throws IOException
    {
        if (commitMagicPosList.size() > 0)
        {
            writer.flushBuffer();

            for (long pos : commitMagicPosList)
            {
                randomAccessFile.seek(pos);
                randomAccessFile.writeByte(COMMIT_MAGIC);
            }

            commitMagicPosList.clear();

            fileChannel.force(false);
            fileChannel.position(fileChannel.size());
        }
    }

    void cleanOldLogs()
    {
        cleanOldLogs(nextLogId);
    }

    void cleanOldLogs(long maxLogId)
    {
        try
        {
            logger.info(String.format("clean old logs before %d begin ...", maxLogId));

            File[] files = new File(dir).listFiles();
            for (File file : files)
            {
                if (!file.isFile() || file.getName().equals(LOG_FILE_NAME) || !file.getName().startsWith("ocean.") || !file.getName().endsWith(".olog"))
                {
                    continue;
                }

                String fileName = file.getName();
                int beginIndex = fileName.indexOf('-') + 1;
                int endIndex = fileName.indexOf('.', beginIndex);
                long fileLogEnd = Long.parseLong(fileName.substring(beginIndex, endIndex));

                if (fileLogEnd < maxLogId)
                {
                    if (!file.delete())
                    {
                        logger.warn(String.format("delete log file %s failed", file.getPath()));
                    }
                }
            }

            logger.info(String.format("clean old logs before %d end", maxLogId));

        }
        catch (Exception e)
        {
            logger.error(String.format("clean old logs before %d error", maxLogId), e);
        }
    }

    public static void mergeLog(File input, File output) throws Exception
    {
        RandomAccessFile file = new RandomAccessFile(input, "r");
        FileChannel fileChannel = file.getChannel();
        final BufferedFileChannelReader reader = BufferedFileChannelReader.wrap(fileChannel);
        LogFrameInfo totalLogFrame = new LogFrameInfo();
        totalLogFrame.logId = Long.MAX_VALUE;
        totalLogFrame.logTime = Long.MAX_VALUE;
        totalLogFrame.tablePages = new HashMap<String, Map<Long, Page>>();
        while (reader.position() < reader.size())
        {
            LogFrameInfo logFrame = new LogFrameInfo();
            logFrame.tablePages = totalLogFrame.tablePages;
            logFrame.read(reader);
            if (logFrame.logId < totalLogFrame.logId)
            {
                totalLogFrame.logId = logFrame.logId;
                totalLogFrame.logTime = logFrame.logTime;
            }
        }

        file.close();

        FileOutputStream outputStream = new FileOutputStream(output, false);
        fileChannel = outputStream.getChannel();
        BufferedFileChannelWriter writer = BufferedFileChannelWriter.wrap(fileChannel);
        totalLogFrame.write(writer);
        writer.write(COMMIT_MAGIC);
        writer.flush();
        outputStream.close();

        for (Map.Entry<String, Map<Long, Page>> entry : totalLogFrame.tablePages.entrySet())
        {
            Map<Long, Page> pages = entry.getValue();
            if (pages.isEmpty())
            {
                continue;
            }

            for (Map.Entry<Long, Page> pageEntry : pages.entrySet())
            {
                PagePool.put(pageEntry.getValue());
            }

            pages.clear();
        }

        totalLogFrame.tablePages = null;
    }

    public static boolean checkFile(File logFile) throws Exception
    {
        final RandomAccessFile raf = new RandomAccessFile(logFile, "r");
        final FileChannel fc = raf.getChannel();
        final BufferedFileChannelReader reader = BufferedFileChannelReader.wrap(fc);

        final Date date = new Date();
        final SimpleDateFormat dataFormatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        int status = ST_NORMAL;
        while (reader.position() < reader.size())
        {
            try
            {
                int magic = reader.read();
                if (magic != FRAME_MAGIC)
                {
                    System.out.println("crashed log file: wrong FRAME_MAGIC " + magic);
                    System.exit(1);
                }

                final long logId = reader.readLong();
                final long logTime = reader.readLong();

                date.setTime(logTime);
                System.out.println(String.format("log fame begin:id=%d,time=%s", logId, dataFormatter.format(date)));

                long size = reader.readLong();
                if (size < 0)
                {
                    System.out.println("crashed log file: wrong log frame size " + size);
                    System.exit(2);
                }

                reader.jump(size);
                magic = reader.read();
                if (magic == -1)
                {
                    status = ST_LOGGING;
                    break;
                }

                if (magic != LOGED_MAGIC)
                {
                    System.out.println("crashed log file: wrong LOGED_MAGIC " + magic);
                    System.exit(3);
                }

                magic = reader.read();
                if (magic == -1 || magic == 0)
                {
                    status = ST_LOGGED;
                }
                else if (magic != COMMIT_MAGIC)
                {
                    System.out.println("crashed log file: wrong COMMIT_MAGIC " + magic);
                    System.exit(4);
                }
                else if (status != ST_NORMAL)
                {
                    System.out.println("crashed log file: wrong prev log status " + status);
                    System.exit(5);
                }
            }
            catch (IOException e)
            {
                status = ST_LOGGING;
                break;
            }
        }

        raf.close();

        switch (status)
        {
            case ST_NORMAL:
                System.out.println("normal");
                return true;

            case ST_LOGGED:
                System.out.println("logged");
                return false;

            case ST_LOGGING:
                System.out.println("logging");
                return false;

            default:
                System.out.println("unknown");
                return false;
        }
    }

    private void checkLogFile(File file) throws Exception
    {
        randomAccessFile = new RandomAccessFile(file, "rw");
        fileChannel = randomAccessFile.getChannel();
        final BufferedFileChannelReader reader = BufferedFileChannelReader.wrap(fileChannel);

        final HashMap<String, RandomAccessFile> redoTableFiles = new HashMap<>();

        startLogId = 0;
        nextLogId = 1;
        int status = ST_NORMAL;
        long frameStart = -1;
        while (reader.position() < reader.size())
        {
            try
            {
                frameStart = reader.position();

                int magic = reader.read();
                if (magic != FRAME_MAGIC)
                {
                    throw new Error("crashed log file: wrong FRAME_MAGIC " + magic);
                }

                final long logId = reader.readLong();
                final long logTime = reader.readLong(); // log time
                if (logTime < lastBackupTime)
                {
                    lastBackupTime = logTime;
                }

                long size = reader.readLong();
                if (size < 0)
                {
                    throw new Error("crashed log file: wrong log frame size " + size);
                }

                reader.jump(size);
                magic = reader.read();
                if (magic == -1)
                {
                    status = ST_LOGGING;
                    break;
                }

                if (magic != LOGED_MAGIC)
                {
                    throw new Error("crashed log file: wrong LOGED_MAGIC " + magic);
                }

                if (startLogId == 0)
                {
                    startLogId = logId;
                }

                nextLogId = logId + 1;

                magic = reader.read();
                if (magic == -1)
                {
                    status = ST_LOGGED;
                    commitMagicPosList.add(reader.position());
                    randomAccessFile.writeByte(0);
                    reader.clearBuffer();
                }
                else if (magic == 0)
                {
                    status = ST_LOGGED;
                    commitMagicPosList.add(reader.position() - 1);
                }
                else if (magic != COMMIT_MAGIC)
                {
                    throw new Error("crashed log file: wrong COMMIT_MAGIC " + magic);
                }
                else if (status != ST_NORMAL)
                {
                    throw new Error("crashed log file: wrong prev log status " + status);
                }

                if (status == ST_LOGGED)
                {
                    long pos = reader.position();
                    redoLogFrame(redoTableFiles, reader, frameStart, tableFilePathGetter);
                    reader.position(pos);
                    logger.info(String.format("log %d redo success", logId));
                }
            }
            catch (IOException e)
            {
                status = ST_LOGGING;
                break;
            }
        }

        if (status == ST_LOGGING)
        {
            fileChannel.truncate(frameStart);
            fileChannel.force(true);
            logger.info("the last log rollback success");
        }

        if (redoTableFiles.size() > 0)
        {
            for (RandomAccessFile tableFile : redoTableFiles.values())
            {
                tableFile.close();
            }

            redoTableFiles.clear();
        }
    }

    private static void redoLogFrame(Map<String, RandomAccessFile> tableFiles, BufferedFileChannelReader logFileReader, long frameStart,
            TableFilePathGetter tableFilePathGetter) throws IOException
    {
        logFileReader.position(frameStart);
        logFileReader.jump(17); // magic + logId + logTime

        Page page = PagePool.get();
        long size = logFileReader.readLong();
        while (size > 0)
        {
            String tableName = logFileReader.readString();
            RandomAccessFile tableFile = tableFiles.get(tableName);
            if (tableFile == null)
            {
                tableFile = new RandomAccessFile(tableFilePathGetter.getTableFilePath(tableName), "rw");
                tableFiles.put(tableName, tableFile);
            }

            FileChannel fc = tableFile.getChannel();

            ByteBuffer buff = ByteBuffer.wrap(page.data);
            final int pageNum = logFileReader.readInt();
            int i = pageNum;
            while (i-- > 0)
            {
                long pageIndex = logFileReader.readLong();
                logFileReader.read(page.data);
                buff.clear();
                fc.write(buff, pageIndex << Page.PAGE_SIZE_SHIFT);
            }

            size -= getStrSaveLength(tableName) + 4L + (8L + Page.PAGE_SIZE) * pageNum;
        }

        PagePool.put(page);
    }

    private static int getStrSaveLength(String str)
    {
        return BufferedFileChannelWriter.getStrSaveLength(str);
    }

    private static final class LogFrameInfo
    {
        public Map<String, Map<Long, Page>> tablePages;
        public long logId = 0;
        public long logTime = 0;

        public void read(BufferedFileChannelReader reader) throws Exception
        {
            int frameMagic = reader.read();
            if (frameMagic != FRAME_MAGIC)
            {
                throw new RuntimeException("wrong frame magic: " + frameMagic);
            }
            logId = reader.readLong();
            logTime = reader.readLong();
            long frameSize = reader.readLong();
            while (frameSize > 0)
            {
                String tableName = reader.readString();
                frameSize -= getStrSaveLength(tableName);
                int pageNum = reader.readInt();
                frameSize -= 4;
                Map<Long, Page> pages = tablePages.get(tableName);
                if (pages == null)
                {
                    pages = new HashMap<Long, Page>();
                    tablePages.put(tableName, pages);
                }

                while (pageNum-- > 0)
                {
                    long pageIndex = reader.readLong();
                    Page page = PagePool.get();
                    reader.read(page.data);
                    frameSize -= Page.PAGE_SIZE + 8;
                    Page old = pages.put(pageIndex, page);
                    if (old != null)
                    {
                        PagePool.put(old);
                    }
                }
            }

            if (frameSize != 0 || reader.read() != LOGED_MAGIC || reader.read() != COMMIT_MAGIC)
            {
                throw new RuntimeException(String.format("log frame error, logId=%d,logTime=%d", logId, logTime));
            }
        }

        public void write(BufferedFileChannelWriter writer) throws Exception
        {
            long size = 0;
            for (Map.Entry<String, Map<Long, Page>> entry : tablePages.entrySet())
            {
                Map<Long, Page> pages = entry.getValue();
                if (pages.isEmpty())
                {
                    continue;
                }

                size += (Page.PAGE_SIZE + 8L) * pages.size() + getStrSaveLength(entry.getKey()) + 4L;
            }

            if (size == 0)
            {
                return;
            }

            writer.write(FRAME_MAGIC);
            writer.writeLong(logId);
            writer.writeLong(logTime);
            writer.writeLong(size);

            for (Map.Entry<String, Map<Long, Page>> entry : tablePages.entrySet())
            {
                Map<Long, Page> pages = entry.getValue();
                if (pages.isEmpty())
                {
                    continue;
                }

                writer.writeString(entry.getKey());
                writer.writeInt(pages.size());

                for (Map.Entry<Long, Page> pageEntry : pages.entrySet())
                {
                    writer.writeLong(pageEntry.getKey());
                    writer.write(pageEntry.getValue().data);
                }
            }

            writer.write(LOGED_MAGIC);
        }
    }
}
