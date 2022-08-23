package ocean;

import common.Conf;
import concurrent.AsyncActuator;
import concurrent.CommonScheduleExecutor;
import concurrent.ScheduleExecutor;
import concurrent.SerializedRunnableExecutor;
import ocean.db.OceanDb;
import ocean.tablemodel.FileTable;
import ocean.tablemodel.TableManager;
import ocean.transaction.RecordLocks;
import org.apache.log4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public final class Ocean
{
    @SuppressWarnings("checkstyle:ConstantName")
    private static final Logger logger = Logger.getLogger("ocean");
    public static final Ocean INSTANCE = new Ocean();

    private Conf conf;
    private int id;
    private final Map<String, Integer> lockName2Order;

    private SerializedRunnableExecutor serializedExecutor;
    private ScheduleExecutor scheduleExecutor;
    /**
     * 单线程实现的定时任务线程池。 执行flush、backup和cleanupLocks三个定时任务。 使用单线程是为了避免上述任务并发执行吗？
     */
    private ScheduledExecutorService flushExecutor;
    private ReadWriteLock flushLock;
    /**
     * flush任务的执行时间间隔，单位是秒
     */
    private int flushPeriod = 60;
    private final AtomicLong runningProcedureCount = new AtomicLong(0L);
    private final ConcurrentHashMap<Class<? extends Procedure>, ProcedureStat> procedureStats = new ConcurrentHashMap<>(128);

    private Ocean()
    {
        lockName2Order = new HashMap<>();
    }

    public static Ocean getInstance()
    {
        return INSTANCE;
    }

    public int getId()
    {
        return id;
    }

    public Conf getConf()
    {
        return conf;
    }

    public long getRunningProcedureCount()
    {
        return runningProcedureCount.get();
    }

    public void init(Conf conf) throws Exception
    {
        this.conf = conf;
        this.id = conf.getId();
        if (id < 0 || id >= 4096)
        {
            throw new RuntimeException("wrong id " + id);
        }
        TableManager.getInstance().setId(id);

        ocean.db.OceanDb.getIns().init(conf);
        if (ocean.db.OceanDb.getIns().checkNeedTransform())
        {
            System.exit(200);
        }

        String tablesClassName = conf.getTablesClassName();
        if (tablesClassName == null || tablesClassName.equals(""))
        {
            tablesClassName = "ocean.table.Tables";
        }
        Class.forName(tablesClassName).newInstance();

        int threadNum = conf.getThreadNum();
        AsyncActuator asyncActuator = new AsyncActuator();
        asyncActuator.startQueueHandler(threadNum);
        this.serializedExecutor = asyncActuator;
        CommonScheduleExecutor commonScheduleExecutor = new CommonScheduleExecutor();
        commonScheduleExecutor.init(Math.max(3, threadNum / 10), "Ocean-Schedule-");
        this.scheduleExecutor = commonScheduleExecutor;

        flushPeriod = conf.getFlushPeriod();
        flushExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(null, r, "ocean-flush-thread");
            if (t.isDaemon())
            {
                t.setDaemon(false);
            }
            if (t.getPriority() != Thread.NORM_PRIORITY)
            {
                t.setPriority(Thread.NORM_PRIORITY);
            }
            t.setUncaughtExceptionHandler((thread, e) -> logger.error(e.getMessage(), e));
            return t;
        });

        flushLock = new ReentrantReadWriteLock();
    }

    public void start() throws Exception
    {
        OceanDb.getIns().start();

        flushExecutor.scheduleAtFixedRate(() -> {
            try
            {
                flush(false);
            }
            catch (Throwable e)
            {
                logger.fatal("flush error", e);
            }
        }, flushPeriod, flushPeriod, TimeUnit.SECONDS);

        int initialDelay = flushPeriod / 2 + flushPeriod;
        flushExecutor.scheduleAtFixedRate(OceanDb.getIns()::checkAndBackup, initialDelay, flushPeriod, TimeUnit.SECONDS);

        flushExecutor.scheduleAtFixedRate(this::cleanupLocks, 10, 10, TimeUnit.MINUTES);
    }

    public void stop() throws Exception
    {
        logger.info("ocean stop begin");
        logger.info("start to shutdown procedure executor");
        serializedExecutor.shutdown();
        scheduleExecutor.shutdown();

        logger.info("start to shutdown flush executor");
        flushExecutor.execute(() -> flush(true));

        flushExecutor.shutdown();
        while (!flushExecutor.awaitTermination(1, TimeUnit.SECONDS))
        {
            logger.info("waiting ocean flush executor shutdown ...");
        }
        logger.info("shutdown flush executor success");

        OceanDb.getIns().shutdown();
    }

    public SerializedRunnableExecutor getSerializedExecutor()
    {
        return serializedExecutor;
    }

    public ScheduleExecutor getScheduleExecutor()
    {
        return scheduleExecutor;
    }

    public Lock getFlushReadLock()
    {
        return flushLock.readLock();
    }

    /**
     * FIXME 应该改成监听接口？
     */
    public void onProcedureRunBegin(Procedure p)
    {
        runningProcedureCount.incrementAndGet();

        ProcedureStat stat = procedureStats.get(p.getClass());
        if (stat == null)
        {
            stat = new ProcedureStat();
            ProcedureStat oldStat = procedureStats.putIfAbsent(p.getClass(), stat);
            if (oldStat != null)
            {
                stat = oldStat;
            }
        }

        stat.onRunBegin();
    }

    /**
     * FIXME 应该改成监听接口？
     */
    public void onProcedureRunEnd(Procedure p, long usedTime)
    {
        runningProcedureCount.decrementAndGet();

        ProcedureStat stat = procedureStats.get(p.getClass());
        stat.onRunEnd(usedTime);
    }

    public Integer getLockOrder(String lockName)
    {
        Integer order = lockName2Order.get(lockName);
        if (order == null)
        {
            order = lockName2Order.size() + 1;
            lockName2Order.put(lockName, order);
        }
        return order;
    }

    public Lock getFlushWriteLock()
    {
        return flushLock.writeLock();
    }

    public void startFlush()
    {
        flushExecutor.execute(() -> flush(false));
    }

    private void flush(boolean stop)
    {
        logger.info(String.format("ocean snapshot begin"));
        Lock lock = flushLock.writeLock();
        try
        {
            while (!lock.tryLock(1000L, TimeUnit.MILLISECONDS))
            {
                StringBuilder sb = new StringBuilder();
                sb.append(String.format("ocean flush try lock timeout, next procedure id is %d, %d running procedure are ", Procedure.NEXT_ID.get(),
                        runningProcedureCount.get()));
                sb.append('{');
                boolean first = true;
                for (Map.Entry<Class<? extends Procedure>, ProcedureStat> entry : procedureStats.entrySet())
                {
                    if (entry.getValue().getRunningCount() <= 0)
                    {
                        continue;
                    }

                    if (!first)
                    {
                        sb.append(',');
                    }

                    first = false;
                    sb.append(entry.getKey().getName());
                    sb.append(':');
                    sb.append(entry.getValue());
                }

                sb.append('}');
                logger.warn(sb.toString());

                Thread.sleep(1000L);
            }
        }
        catch (InterruptedException e)
        {
            logger.error(String.format("ocean flush try lock Interrupted!"));
            return;
        }

        List<FileTable<?, ?>> changedTables;
        try
        {
            changedTables = TableManager.getInstance().getChangedTables();
        }
        finally
        {
            lock.unlock();
        }

        if (changedTables.isEmpty())
        {
            logger.info(String.format("ocean snapshot end, no change"));
            return;
        }

        logger.info(String.format("ocean flush begin, changed table num:" + changedTables.size()));

        for (FileTable<?, ?> fileTable : changedTables)
        {
            try
            {
                fileTable.flush();
            }
            catch (Exception e)
            {
                logger.error(String.format("table %d flush error", fileTable.getId()), e);
            }

            fileTable.clearFlush();
        }

        OceanDb.getIns().flush(stop);

        logger.info(String.format("ocean flush end"));
    }

    private void cleanupLocks()
    {
        logger.info(String.format("ocean cleanup locks begin"));
        Lock lock = flushLock.writeLock();
        lock.lock();
        try
        {
            RecordLocks.INS.cleanup();
        }
        finally
        {
            lock.unlock();
        }
        logger.info(String.format("ocean cleanup locks end"));
    }

    public String dumpProcedureRunInfo()
    {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<Class<? extends Procedure>, ProcedureStat> entry : procedureStats.entrySet())
        {
            if (!first)
            {
                sb.append(',');
            }

            first = false;
            sb.append(entry.getKey().getName());
            sb.append(':');
            sb.append(entry.getValue());
        }

        return sb.toString();
    }

    public String dumpRunningProcedureInfo()
    {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<Class<? extends Procedure>, ProcedureStat> entry : procedureStats.entrySet())
        {
            if (entry.getValue().runningCount <= 0)
            {
                continue;
            }

            if (!first)
            {
                sb.append(',');
            }

            first = false;
            sb.append(entry.getKey().getName());
            sb.append(':');
            sb.append(entry.getValue());
        }

        return sb.toString();
    }

    public String dumpFileTableCacheSize()
    {
        return TableManager.getInstance().dumpFileTableCacheSize();
    }
}
