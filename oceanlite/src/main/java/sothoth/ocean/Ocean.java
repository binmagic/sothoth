package sothoth.ocean;

import meta.common.util.concurrent.NameThreadFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.concurrent.SerializedRunnableExecutor;
import sothoth.ocean.base.Conf;
import sothoth.ocean.db.OceanDb;
import sothoth.ocean.tablemodel.FileTable;
import sothoth.ocean.tablemodel.TableManager;
import sothoth.ocean.transaction.RecordLocks;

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
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    public static final Ocean INSTANCE = new Ocean();

    private Conf conf;
    private int id;
    private final Map<String, Integer> lockName2Order;
    /**
     * 异步任务串行化执行器，由任务的queueKey决定是否需要串行
     */
    private SerializedRunnableExecutor serializedExecutor;
    /**
     * 定时任务执行器，暂不支持任务串行执行，所有任务都并行执行。如果需要支持串行，后续可以升级
     */
    private ScheduledExecutorService scheduleExecutor;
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

        // 初始化落盘存储的子模块
        OceanDb.getIns().init(conf);
        // 检查数据库是否需要迁移。
        // 所谓迁移，是指元数据发生了变化，已经存储的旧数据需要根据新的元数据的定义进行转换
        // 框架事先存储了旧的元数据，就是db/data/_meta_文件，所以框架才能对新旧元数据进行比较
        if (OceanDb.getIns().checkNeedTransform())
        {
            System.exit(200);
        }

        String tablesClassName = conf.getTablesClassName();
        if (tablesClassName == null || tablesClassName.isEmpty())
        {
            tablesClassName = "sothoth.test.table.Tables";
        }
        // 这里是为了执行一下Tables类的构建器
        Class.forName(tablesClassName).getDeclaredConstructor().newInstance();

        flushPeriod = conf.getFlushPeriod();
        flushExecutor = Executors.newSingleThreadScheduledExecutor(new NameThreadFactory("ocean-flush-thread"));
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
                LOGGER.error("flush error", e);
            }
        }, flushPeriod, flushPeriod, TimeUnit.SECONDS);

        int initialDelay = flushPeriod / 2 + flushPeriod;
        flushExecutor.scheduleAtFixedRate(OceanDb.getIns()::checkAndBackup, initialDelay, flushPeriod, TimeUnit.SECONDS);

        flushExecutor.scheduleAtFixedRate(this::cleanupLocks, 10, 10, TimeUnit.MINUTES);
    }

    public void stop() throws Exception
    {
        LOGGER.info("ocean stop begin");
        LOGGER.info("start to shutdown procedure executor");
        if (serializedExecutor != null)
        {
            serializedExecutor.shutdown();
        }
        if (scheduleExecutor != null)
        {
            scheduleExecutor.shutdown();
            if (scheduleExecutor.awaitTermination(1, TimeUnit.SECONDS))
            {
                LOGGER.info("shutdown procedure executor success");
            }
        }

        LOGGER.info("start to shutdown flush executor");
        flushExecutor.execute(() -> flush(true));

        flushExecutor.shutdown();
        while (!flushExecutor.awaitTermination(1, TimeUnit.SECONDS))
        {
            LOGGER.info("waiting ocean flush executor shutdown ...");
        }
        LOGGER.info("shutdown flush executor success");

        OceanDb.getIns().shutdown();
    }

    public SerializedRunnableExecutor getSerializedExecutor()
    {
        return serializedExecutor;
    }

    public void setSerializedExecutor(SerializedRunnableExecutor serializedExecutor)
    {
        this.serializedExecutor = serializedExecutor;
    }

    public ScheduledExecutorService getScheduleExecutor()
    {
        return scheduleExecutor;
    }

    public void setScheduleExecutor(ScheduledExecutorService scheduleExecutor)
    {
        this.scheduleExecutor = scheduleExecutor;
    }

    public Lock getFlushReadLock()
    {
        return flushLock.readLock();
    }

    public Lock getFlushWriteLock()
    {
        return flushLock.writeLock();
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
        return lockName2Order.computeIfAbsent(lockName, k -> lockName2Order.size() + 1);
    }

    public void startFlush()
    {
        flushExecutor.execute(() -> flush(false));
    }

    private void flush(boolean stop)
    {
        LOGGER.info("ocean snapshot begin");
        Lock lock = getFlushWriteLock();
        List<FileTable<?, ?>> changedTables;
        try
        {
            while (!lock.tryLock(1000L, TimeUnit.MILLISECONDS))
            {
                onWriteLockFetchFailure();
                Thread.sleep(1000L);
            }
            changedTables = TableManager.getInstance().getChangedTables();
        }
        catch (InterruptedException e)
        {
            LOGGER.error("ocean flush try lock Interrupted!");
            return;
        }
        finally
        {
            // 释放写锁
            lock.unlock();
        }

        if (changedTables.isEmpty())
        {
            LOGGER.info("ocean snapshot end, no change");
            return;
        }

        LOGGER.info("ocean flush begin, changed table num:{}", changedTables.size());

        for (FileTable<?, ?> fileTable : changedTables)
        {
            try
            {
                fileTable.flush();
            }
            catch (Exception e)
            {
                LOGGER.error("table {} flush error", fileTable.getId(), e);
            }

            fileTable.clearFlush();
        }

        OceanDb.getIns().flush(stop);

        LOGGER.info("ocean flush end");
    }

    /**
     * 数据落盘时，获取写锁失败的操作
     */
    private void onWriteLockFetchFailure()
    {
        StringBuilder sb = new StringBuilder();
        sb.append(
            String.format("ocean flush try lock timeout, next procedure id is %d, %d running procedure are ", Procedure.NEXT_ID.get(), runningProcedureCount.get()));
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
        LOGGER.warn(sb.toString());
    }

    private void cleanupLocks()
    {
        LOGGER.info("ocean cleanup locks begin");
        Lock lock = getFlushWriteLock();
        lock.lock();
        try
        {
            RecordLocks.INS.cleanup();
        }
        finally
        {
            lock.unlock();
        }
        LOGGER.info("ocean cleanup locks end");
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
