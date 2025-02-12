package sothoth.ocean;

import meta.common.util.ExceptionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.concurrent.Task;
import sothoth.ocean.transaction.LockOrderException;
import sothoth.ocean.transaction.OceanLockInterrupted;
import sothoth.ocean.transaction.Transaction;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.Lock;

/**
 * Procedure可能会以同步方式嵌套调用，也就是说，一个Procedure的process方法里创建并调用另一个Procedure的call方法
 */
public abstract class Procedure extends Task
{
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    public static final AtomicLong NEXT_ID = new AtomicLong();

    // stats
    private static final AtomicLong REDO_TOTAL = new AtomicLong();
    private static final AtomicLong CANCEL_TOTAL = new AtomicLong();

    // listeners
    private static final List<Result> LISTENERS = new CopyOnWriteArrayList<>();

    private static final boolean ID_GEN_OPT = true;
    private long id = ID_GEN_OPT ? 0 : NEXT_ID.getAndIncrement();
    private int redoNum = 0;
    private int maxRedoNum = 8;
    private Ocean ocean;

    public Procedure()
    {
        this(null);
    }

    public Procedure(String key)
    {
        super(key);
        setOcean(Ocean.getInstance());
    }

    public long getId()
    {
        return id;
    }

    public void setOcean(Ocean ocean)
    {
        this.ocean = ocean;
    }

    public final void submit()
    {
        this.ocean.getSerializedExecutor().addQueueTask(getKey(), this);
    }

    public final void submit(int maxRedoNum)
    {
        this.maxRedoNum = maxRedoNum;
        submit();
    }

    public final void schedule(long delay)
    {
        this.ocean.getScheduleExecutor().schedule(() -> this.submit(), delay, TimeUnit.MILLISECONDS);
    }

    @Override
    public final void exec()
    {
        call();
    }

    public final boolean call(int maxRedoNum)
    {
        this.maxRedoNum = maxRedoNum;
        return call();
    }

    public final boolean call()
    {
        // 获取当前线程的事务，是一个ThreadLocal对象
        final Transaction trans = Transaction.begin();
        final boolean isTopTransaction = trans.isTop();

        beforeProcess();
        if (!isTopTransaction)
        {
            // 创建一个新的保存点，i是保存点的序号，用于回滚。
            int i = trans.beginSavePoint();
            try
            {
                if (process())
                {
                    return true;
                }
                else
                {
                    trans.rollback(i);
                }
            }
            catch (LockOrderException e)
            {
                trans.rollback(i);
                throw e;
            }
            catch (Exception e)
            {
                trans.rollback(i);
                exceptionCaught(e);
                LOGGER.error("sub procedure process {} error, stack = {}", getClass().getName(), ExceptionUtils.getStackTrace(e));
                throw new RuntimeException("call sub procedure exception", e);
            }
        }
        else
        {
            // 这是事务还没有创建保存点的情况，可以理解为新事务第一次被触发
            // 也说明这个Procedure是顶层Procedure
            trans.setProcedureId(id);
            // 这里获得的是一个Ocean框架全局读锁，也就是当系统flush或者清理锁的时候不能执行Procedure
            final Lock lock = this.ocean.getFlushReadLock();
            try
            {
                lock.lockInterruptibly();
            }
            catch (InterruptedException e)
            {
                throw new OceanLockInterrupted(e);
            }

            long procedureBeginTime = System.currentTimeMillis();
            try
            {
                this.ocean.onProcedureRunBegin(this);
                trans.beginSavePoint();
                boolean result;
                boolean needRedo = false;
                try
                {
                    result = process();
                }
                catch (LockOrderException e)
                {
                    result = false;
                    needRedo = true;
                }
                catch (Throwable e)
                {
                    result = false;
                    exceptionCaught(e);
                    LOGGER.error("procedure {} process error, stack = {}", getClass().getName(), ExceptionUtils.getStackTrace(e));
                }

                afterProcess(trans, result);
                if (needRedo)
                {
                    tryRedo();
                }
                return result;
            }
            catch (Throwable throwable)
            {
                trans.finish(false);
                LOGGER.error("call procedure {} error, stack = {}", getClass().getName(), ExceptionUtils.getStackTrace(throwable));
            }
            finally
            {
                // 释放读锁
                lock.unlock();
                this.ocean.onProcedureRunEnd(this, System.currentTimeMillis() - procedureBeginTime);
            }
        }
        return false;
    }

    private void beforeProcess()
    {
        if (ID_GEN_OPT)
        {
            id = NEXT_ID.getAndIncrement();
        }
    }

    private void afterProcess(Transaction trans, boolean result)
    {
        // 事务已经执行完，不能再添加操作了？
        trans.setReadOnly(true);

        // 成功提交，失败回滚
        try
        {
            if (result)
            {
                // 顶层Procedure负责提交事务
                trans.commit();
            }
            else
            {
                trans.rollback();
            }
        }
        catch (Throwable throwable)
        {
            if (result)
            {
                LOGGER.error("commit procedure {} error, stack = {}", getClass().getName(), ExceptionUtils.getStackTrace(throwable));
            }
            else
            {
                LOGGER.error("rollback procedure {} error, stack = {}", getClass().getName(), ExceptionUtils.getStackTrace(throwable));
            }
        }

        if (result)
        {
            try
            {
                trans.notifyListeners();
            }
            catch (Throwable e)
            {
                LOGGER.error("procedure {} notify error, stack = {}", getClass().getName(), ExceptionUtils.getStackTrace(e));
            }
        }

        try
        {
            notifyResult(result);
        }
        catch (Throwable throwable)
        {
            LOGGER.error("procedure {} notify result error, stack = {}", getClass().getName(), ExceptionUtils.getStackTrace(throwable));
        }
        // 销毁事务
        trans.finish(result);
    }

    /**
     * 尝试重试
     * <br>
     * 如果重试次数少于最大重试次数，才能启动重试，否则放弃重试
     */
    private void tryRedo()
    {
        if (redoNum < maxRedoNum)
        {
            redo();
        }
        else
        {
            long total = CANCEL_TOTAL.incrementAndGet();
            LOGGER.error("procedure {} cancel:id={},cancelTotal={},procedureTotal={}", getClass().getName(), id, total, NEXT_ID.get());
        }
    }

    /**
     * Redo不是立即重试，而是放到线程池里延时执行
     */
    private void redo()
    {
        long delay = calcRedoDelay();
        schedule(delay);
        long total = REDO_TOTAL.incrementAndGet();
        LOGGER.warn("procedure {} redo:id={},redoNum={},delay={},redoTotal={},procedureTotal={}", getClass().getName(), id, redoNum, delay, total,
                NEXT_ID.get());
    }

    /**
     * 根据重试的次数计算本次重试的延时时间
     *
     * @return 重试的延时时间
     */
    private long calcRedoDelay()
    {
        long delay = (10L << redoNum++) + 10L * redoNum;
        if (delay > 1280)
        {
            delay = 1280 + (redoNum % 5) * 50;
        }
        return delay;
    }

    /**
     * 具体的业务逻辑。
     * <br>
     * 我们假定一个业务逻辑由一系列更小的操作组成，如果执行中途有错误，返回false，如果一直都正确，最后返回true。返回false或者抛出违例都会使事务回滚
     *
     * @return 如果执行中途有错误，返回false，如果一直都正确，最后返回true
     */
    protected abstract boolean process() throws Exception;

    protected void exceptionCaught(Throwable cause)
    {

    }

    private void notifyResult(boolean commit)
    {
        if (LISTENERS.isEmpty())
        {
            return;
        }

        if (commit)
        {
            for (Result task : LISTENERS)
            {
                try
                {
                    task.onCommit();
                }
                catch (Throwable e)
                {
                    LOGGER.error("procedure {} notifyResult error, stack = {}", getClass().getName(), ExceptionUtils.getStackTrace(e));
                }
            }
        }
        else
        {
            for (Result task : LISTENERS)
            {
                try
                {
                    task.onRollback();
                }
                catch (Throwable e)
                {
                    LOGGER.error("procedure {} notifyResult error, stack = {}", getClass().getName(), ExceptionUtils.getStackTrace(e));
                }
            }
        }
    }

    public static boolean isInProcedure()
    {
        Transaction transaction = Transaction.getCurrentTransaction();
        return transaction != null && transaction.getSavePointSize() > 0;
    }

    public static void addResultListener(Result listener)
    {
        LISTENERS.add(listener);
    }

    public static void removeResultListener(Result listener)
    {
        LISTENERS.remove(listener);
    }

    public interface Result
    {
        void onCommit();

        void onRollback();
    }
}
