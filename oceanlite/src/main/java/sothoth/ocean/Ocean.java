package sothoth.ocean;

import meta.common.util.concurrent.NameThreadFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.concurrent.SerializedRunnableExecutor;
import sothoth.ocean.base.Conf;
import sothoth.ocean.db.OceanDb;
import sothoth.ocean.db.OceanDbEnum;
import sothoth.ocean.tablemodel.Flushable;
import sothoth.ocean.tablemodel.FlushableTable;
import sothoth.ocean.tablemodel.HotspotManger;
import sothoth.ocean.tablemodel.Table;
import sothoth.ocean.tablemodel.TableManager;
import sothoth.ocean.transaction.LockOrderChecker;
import sothoth.ocean.transaction.OceanLockInterrupted;
import sothoth.ocean.transaction.RecordLocks;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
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
import java.util.stream.Collectors;

/**
 * [INPUT]: 依赖 base.Conf 的启动配置、db.OceanDb 的存储引擎、tablemodel.TableManager 的表注册表、transaction.RecordLocks 的全局记录锁、
 *          transaction.LockOrderChecker 的锁序校验、tablemodel.HotspotManger 的热数据加载；依赖 sothoth.concurrent.SerializedRunnableExecutor 但只接收外部注入
 * [OUTPUT]: 对外提供单例 getInstance()、init/start/stop 生命周期、flush() 系列落盘入口、dump* 诊断；对包内提供 getFlushReadLock() 与 onProcedureRunBegin/End 给 Procedure 挂钩
 * [POS]: oceanlite 的总装配点。init() 把配置、存储引擎、表、锁、锁序装配起来并起 flush 与死锁巡检线程；
 *        业务线程池 Ocean-Task-N 不在这里创建，由宿主应用 setSerializedExecutor() 注入，改线程模型要同时看消费侧
 * [PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */
public final class Ocean
{
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    private static final Ocean INSTANCE = new Ocean();

    private boolean initFinish;
    private int id;

    private OceanDb oceanDb;

    private String storageEngine;
    /**
     * 保存lockName和lockOrder的映射关系，包含Table用到的所有的锁
     * <br>
     * lockOrder与lockName之间没有内在的逻辑关系，lockOrder是根据查询顺序生成的
     */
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
    private ScheduledExecutorService deadLockCheckExecutor;
    private ReadWriteLock flushLock;
    /**
     * flush任务的执行时间间隔，单位是秒
     */
    private int flushPeriod = 60;

    /**
     * flush任务的执行时间间隔的最小值，单位是秒
     */
    private int minFlushInterval = 60;

    /**
     * flush任务的执行时间间隔的最大值，单位是秒
     */
    private int maxFlushInterval = 60;

    /**
     * flush压力的阈值，单位是条记录。当flush过程中flush的记录数超过这个阈值的2倍，说明系统处于高负载状态，需要加快flush的频率, flush间隔minFlushInterval。当flush过程中flush的记录数小于这个阈值，说明系统处于低负载状态，可以适当降低flush的频率,
     * flush间隔maxFlushInterval。当flush过程中flush的记录数在这个阈值和2倍这个阈值之间，说明系统处于中等负载状态，可以根据flush的记录数动态调整flush的频率
     */
    private int flushPressureThreshold = 10_000;

    private int totalFlushCount = 0;

    private int preFlushInterval = 0;

    /**
     * 统计当前正在执行的Procedure数量
     */
    private final AtomicLong runningProcedureCount = new AtomicLong(0L);
    private final ConcurrentHashMap<Class<? extends Procedure>, ProcedureStat> procedureStats = new ConcurrentHashMap<>(128);
    private HotspotManger hotspotManger;
    private RecordLocks recordLocks;
    private TableManager tableManager;
    private LockOrderChecker lockOrderChecker;
    private Conf conf;

    private Runnable stopHook;

    private Ocean()
    {
        lockName2Order = new HashMap<>();
    }

    public static Ocean getInstance()
    {
        return INSTANCE;
    }

    public void setHotspotManger(HotspotManger hotspotManger)
    {
        this.hotspotManger = hotspotManger;
    }

    public void setRecordLocks(RecordLocks recordLocks)
    {
        this.recordLocks = recordLocks;
    }

    public void setTableManager(TableManager tableManager)
    {
        this.tableManager = tableManager;
    }

    public void setLockOrderChecker(LockOrderChecker lockOrderChecker)
    {
        this.lockOrderChecker = lockOrderChecker;
    }

    public boolean isInitFinish()
    {
        return initFinish;
    }

    public int getId()
    {
        return id;
    }

    public long getRunningProcedureCount()
    {
        return runningProcedureCount.get();
    }

    public void init(Conf conf) throws Exception
    {
        if (initFinish)
        {
            return;
        }
        this.conf = conf;

        setHotspotManger(HotspotManger.getInstance());
        this.hotspotManger.init(conf);
        setRecordLocks(RecordLocks.getInstance());

        storageEngine = conf.getStorageEngine();

        this.id = conf.getId();
        if (id < 0 || id >= 4096)
        {
            throw new RuntimeException("wrong id " + id);
        }

        setTableManager(TableManager.getInstance());
        this.tableManager.setDatabaseId(id);

        oceanDb = OceanDbEnum.getOceanDb(conf.getStorageEngine());
        // 初始化落盘存储的子模块
        if (oceanDb == null)
        {
            throw new RuntimeException("wrong storage engine: " + storageEngine);
        }

        oceanDb.init(conf);
        if (oceanDb.isUnAvailable())
        {
            System.exit(200);
        }

        String tablesClassName = conf.getTablesClassName();
        if (tablesClassName == null || tablesClassName.isEmpty())
        {
            tablesClassName = "sothoth.test.ocean.table.Tables";
        }
        // 这里是为了执行一下Tables类的构建器
        Class.forName(tablesClassName).getDeclaredConstructor().newInstance();
        this.lockOrderChecker = LockOrderChecker.INSTANCE;
        if (conf.isCheckLockOrder())
        {
            this.lockOrderChecker.initializeLockIdMap(conf);
        }
        else
        {
            for (Table<?, ?> table : tableManager.getAllTable())
            {
                table.setLockOrder(getLockOrder(table.getLockName()));
            }
        }

        this.tableManager.getAllTable().stream().filter(t -> t instanceof FlushableTable).map(t -> (Flushable)t).forEach(Flushable::loadHotKeys);
        this.hotspotManger.doLoadHotData();

        flushPeriod = conf.getFlushPeriod();
        minFlushInterval = conf.getMinFlushInterval() > 0 ? conf.getMinFlushInterval() : minFlushInterval;
        maxFlushInterval = conf.getMaxFlushInterval() > 0 ? conf.getMaxFlushInterval() : maxFlushInterval;
        flushPressureThreshold = conf.getFlushPressureThreshold() > 0 ? conf.getFlushPressureThreshold() : flushPressureThreshold;
        flushExecutor = Executors.newSingleThreadScheduledExecutor(new NameThreadFactory("ocean-flush-thread"));
        flushLock = new ReentrantReadWriteLock();

        if (conf.isCheckDeadLock())
        {
            deadLockCheckExecutor = Executors.newSingleThreadScheduledExecutor(new NameThreadFactory("ocean-deadlock-check-thread"));
        }

        initFinish = true;
    }

    public void start()
    {
        start(null);
    }

    public void start(Runnable stopHook)
    {
        flushExecutor.schedule(() -> flush(), minFlushInterval, TimeUnit.SECONDS);
        // 每隔10分钟清理一次锁
        flushExecutor.scheduleAtFixedRate(this::cleanupLocks, 10, 10, TimeUnit.MINUTES);
        if (conf.isCheckDeadLock())
        {
            deadLockCheckExecutor.scheduleAtFixedRate(this::checkDeadlock, 10, conf.getCheckDeadLockPeriod(), TimeUnit.SECONDS);
        }
        oceanDb.start(flushExecutor);
        this.stopHook = stopHook;
    }

    public void triggerStopHook()
    {
        if (stopHook != null)
        {
            stopHook.run();
        }
        else
        {
            Runtime.getRuntime().halt(1000);
        }
    }

    /**
     * 这里主要是关闭各个线程池里的线程
     */
    public void stop() throws Exception
    {
        LOGGER.info("ocean stop begin");
        if (serializedExecutor != null)
        {
            LOGGER.info("start to shutdown procedure executor");
            serializedExecutor.shutdown();
        }

        if (scheduleExecutor != null)
        {
            LOGGER.info("start to shutdown schedule executor");
            scheduleExecutor.shutdown();
            if (scheduleExecutor.awaitTermination(1, TimeUnit.SECONDS))
            {
                LOGGER.info("shutdown schedule executor success");
            }
            else
            {
                LOGGER.error("shutdown schedule executor fail");
            }
        }

        LOGGER.info("start to shutdown flush executor");
        try
        {
            flushExecutor.submit(() -> flush(true)).get();
            flushExecutor.submit(this::flushHotKeys).get();
        }
        catch (Exception e)
        {
            LOGGER.error("shut down error: ", e);
        }
        flushExecutor.shutdown();
        while (!flushExecutor.awaitTermination(1, TimeUnit.SECONDS))
        {
            LOGGER.info("waiting ocean flush executor shutdown ...");
        }
        LOGGER.info("shutdown flush executor success");
        if (conf.isCheckDeadLock())
        {
            deadLockCheckExecutor.shutdown();
            while (!deadLockCheckExecutor.awaitTermination(1, TimeUnit.SECONDS))
            {
                LOGGER.info("waiting ocean deadlock check executor shutdown ...");
            }
            LOGGER.info("shutdown deadlock check executor success");
        }
        Thread.sleep(1000);

        LOGGER.info("start shutdown ocean db");
        oceanDb.shutdown();
        LOGGER.info("shutdown ocean db success");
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

    Lock getFlushReadLock()
    {
        return flushLock.readLock();
    }

    Lock getFlushWriteLock()
    {
        return flushLock.writeLock();
    }

    public OceanDb getOceanDb()
    {
        return oceanDb;
    }

    /**
     * FIXME 应该改成监听接口？
     */
    void onProcedureRunBegin(Procedure p)
    {
        runningProcedureCount.incrementAndGet();
        ProcedureStat stat = procedureStats.computeIfAbsent(p.getClass(), k -> new ProcedureStat(k.getName()));
        stat.onRunBegin();
    }

    /**
     * FIXME 应该改成监听接口？
     */
    void onProcedureRunEnd(Procedure p, long usedTime)
    {
        runningProcedureCount.decrementAndGet();
        ProcedureStat stat = procedureStats.get(p.getClass());
        stat.onRunEnd(usedTime);
    }

    /**
     * 把锁的名称转化成整数，这个整数从1开始，表示加入锁集合的顺序。
     *
     * @param lockName 锁的名称
     * @return 加入锁集合的顺序，从1开始
     */
    public int getLockOrder(String lockName)
    {
        return lockName2Order.computeIfAbsent(lockName, k -> lockName2Order.size() + 1);
    }

    /**
     * test中用
     */
    public void flushInExecutor()
    {
        flushExecutor.submit(() -> Ocean.this.flush());
        try
        {
            Thread.sleep(1000);
        }
        catch (InterruptedException e)
        {
            throw new RuntimeException(e);
        }
    }

    /**
     * 高负载尽量加速tick、中等负载慢慢减少tick时间、低负载证明tick时间比较合理，不需要变化、空闲说明tick太快了，需要增加一点时间
     */
    protected int computeNextFlushInterval()
    {
        if (totalFlushCount >= flushPressureThreshold * 2)
        {
            return minFlushInterval;
        }
        else if (totalFlushCount < flushPressureThreshold)
        {
            return maxFlushInterval;
        }
        else
        {   // totalFlushCount在flushPressureThreshold和2倍flushPressureThreshold之间，说明系统处于中等负载状态，逐步调整flush的间隔
            return Math.max(preFlushInterval - 10, minFlushInterval);
        }
    }

    public void flush()
    {
        try
        {
            flush(false);
        }
        catch (Exception e)
        {
            LOGGER.error("flush error", e);
        }
        finally
        {
            int delay = computeNextFlushInterval();
            flushExecutor.schedule(() -> flush(), delay, TimeUnit.SECONDS);
            preFlushInterval = delay;
            LOGGER.info("next flush schedule in {} seconds, totalFlushCount is {}, flushPressureThreshold is {}", delay, totalFlushCount,
                    flushPressureThreshold);
        }
    }

    private void flush(boolean stop)
    {
        LOGGER.info("ocean snapshot begin");
        oceanDb.beforeFlush();
        Lock writeLock = getFlushWriteLock();
        List<FlushableTable<?, ?>> changedTables;
        try
        {
            // Stop the world
            while (!writeLock.tryLock(1000L, TimeUnit.MILLISECONDS))
            {
                // 没有获得写锁，打行日志，等1秒，然后再次尝试获取锁
                onWriteLockFetchFailure();
                Thread.sleep(1000L);
            }
            changedTables = this.tableManager.getChangedTables();
        }
        catch (InterruptedException e)
        {
            LOGGER.error("ocean flush try writeLock Interrupted!");
            return;
        }
        finally
        {
            // 释放写锁，世界恢复运转
            writeLock.unlock();
        }

        if (changedTables.isEmpty())
        {
            LOGGER.info("ocean snapshot end, no change");
        }
        else
        {
            LOGGER.info("ocean flush begin, changed table num:{}", changedTables.size());
            totalFlushCount = 0;
            Map<String, Integer> flushCountMap = new HashMap<>();
            changedTables.forEach(t -> {
                int count = flushTable(t);
                flushCountMap.put(t.getName(), count);
                totalFlushCount += count;
            });
            oceanDb.flush(stop);
            changedTables.forEach(Flushable::clearFlush);
            flushCountMap.entrySet().stream().sorted((e1, e2) -> Integer.compare(e2.getValue(), e1.getValue()))
                    .forEach(e -> LOGGER.info("flush table {}, flush count {}", e.getKey(), e.getValue()));
            long startTime = System.currentTimeMillis();
            LOGGER.info("ocean flush end, use time {}ms", System.currentTimeMillis() - startTime);
            startTime = System.currentTimeMillis();
            LOGGER.info("ocean after flush begin");
            oceanDb.afterFlush();
            LOGGER.info("ocean after flush end, use time {}ms", System.currentTimeMillis() - startTime);
            changedTables.forEach(Flushable::reset);
        }
    }

    private static int flushTable(FlushableTable<?, ?> table)
    {
        try
        {
            return table.flush();
        }
        catch (Exception e)
        {
            LOGGER.error("table {} flush error", table.getId(), e);
            return 0;
        }
    }

    private void flushHotKeys()
    {
        this.tableManager.getAllTable().parallelStream().filter(t -> t instanceof FlushableTable).map(t -> (Flushable)t).forEach(Flushable::flushHotKeys);
    }

    /**
     * 数据落盘时，获取写锁失败的操作
     */
    private void onWriteLockFetchFailure()
    {
        String head = String.format("ocean flush try lock timeout, next procedure id is %d, %d running procedure are ", Procedure.NEXT_ID.get(),
                runningProcedureCount.get());
        String content = head + '{' + dumpRunningProcedureInfo() + '}';
        LOGGER.warn(content);
    }

    /**
     * 把所有的锁（也就是RecordLock）放回对象池，作为顶层调用者，必须保证没有任何线程正在使用这些锁。
     * <br>
     * 保证的方法是两点：
     * <br>
     * 一：Procedure在执行前需要获取FlushLock的读锁，能获取得到说明没有写锁在使用
     * <br>
     * 二：释放锁之前先获取FlushLock的写锁，能获取到说明没有读锁在使用，也就是没有Procedure在执行事务
     */
    private void cleanupLocks()
    {
        LOGGER.info("ocean cleanup locks begin");
        Lock lock = getFlushWriteLock();
        // Stop the world
        try
        {
            lock.lockInterruptibly();
        }
        catch (InterruptedException e)
        {
            throw new OceanLockInterrupted(e);
        }
        try
        {
            this.recordLocks.cleanup();
        }
        finally
        {
            lock.unlock();
        }
        LOGGER.info("ocean cleanup locks end");
    }

    public String dumpProcedureRunInfo()
    {
        return procedureStats.values().stream().map(ProcedureStat::toString).collect(Collectors.joining(","));
    }

    public String dumpRunningProcedureInfo()
    {
        return procedureStats.values().stream().filter(ProcedureStat::isProcedureRunning).map(ProcedureStat::toString).collect(Collectors.joining(","));
    }

    public String dumpFileTableCacheSize()
    {
        return this.tableManager.dumpFileTableCacheSize();
    }

    public String getStorageEngine()
    {
        return storageEngine;
    }

    public void checkDeadlock()
    {
        long start = System.currentTimeMillis();
        ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
        long[] deadlockedThreadIds = threadMXBean.findDeadlockedThreads();
        if (deadlockedThreadIds != null)
        {
            ThreadInfo[] infoArray = threadMXBean.getThreadInfo(deadlockedThreadIds, true, true);
            LOGGER.warn("dead lock found: ");
            for (ThreadInfo info : infoArray)
            {
                LOGGER.warn(info.toString());
            }
            for (ThreadInfo info : infoArray)
            {
                Thread thread = enumerate(getRootThreadGroup(), true).get(info.getThreadId());
                if (null != thread)
                {
                    LOGGER.warn("try interrupt " + thread);
                    thread.interrupt();
                }
            }
            try
            {
                Thread.sleep(1000);
            }
            catch (InterruptedException e)
            {
                //ignore
            }
            LOGGER.warn("resolve dead lock:" + (threadMXBean.findDeadlockedThreads() == null));
        }
        LOGGER.info("dead lock check consume: {} ms", System.currentTimeMillis() - start);
    }

    public static Map<Long, Thread> enumerate(ThreadGroup group, boolean recurse)
    {
        Thread[] threads = new Thread[256];
        while (true)
        {
            int size = group.enumerate(threads, recurse);
            if (size < threads.length)
            {
                Map<Long, Thread> m = new HashMap<Long, Thread>();
                for (int i = 0; i < size; ++i)
                {
                    Thread thread = threads[i];
                    if (null != thread)
                    {
                        m.put(thread.getId(), thread);
                    }
                }
                return m;
            }
            threads = new Thread[threads.length * 2];
        }
    }

    public static ThreadGroup getRootThreadGroup()
    {
        ThreadGroup root = Thread.currentThread().getThreadGroup();
        for (ThreadGroup p = root.getParent(); null != p; p = p.getParent())
        {
            root = p;
        }
        return root;
    }

    public void flushAndInvalidRecordCache(String tableName, Object key)
    {

        LOGGER.info(String.format("begin flush table record, please wait for %s seconds", flushPeriod * 2));
        scheduleExecutor.schedule(new Procedure()
        {
            @SuppressWarnings("unchecked, rawtypes")
            @Override
            protected boolean process() throws Exception
            {
                Table table = TableManager.getInstance().getTable(tableName);
                if (table == null)
                {
                    LOGGER.info(String.format("table %s  not exist", tableName));
                    return false;
                }
                table.invalidateCache(key);
                LOGGER.info(String.format("invalid cache success, tableName=%s, tableKey=%s", tableName, key.toString()));
                return true;
            }
        }, flushPeriod * 2L, TimeUnit.SECONDS);

    }
}
