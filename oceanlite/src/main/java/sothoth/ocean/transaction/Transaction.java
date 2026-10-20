package sothoth.ocean.transaction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.ocean.Ocean;
import sothoth.ocean.base.Bean;
import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * [INPUT]: 依赖 Ocean 的存储引擎与锁配置、RecordLocks 的记录锁、LockOrderChecker 的锁序、ITable 的表级发布/回滚接口、SavePoint 的保存点
 * [OUTPUT]: 对外提供 begin()/current()/getCurrentTransaction() 的 ThreadLocal 事务入口、beginSavePoint/rollback 的保存点管理、
 *           commit/notifyListeners/finish 的收尾三段
 * [POS]: 线程级事务载体，Procedure 的事务语义全部落在它身上。commit() 只跑 SavePoint 的 log（TableLocalCache 那几个 log 的 commit 是空实现），
 *        真正把线程本地缓存发布到共享缓存的 table.commit() 只在 finish() 里发生——这个区分是框架"提交可见性"契约的根源，
 *        调用次序见 Procedure.afterProcess()
 * [PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */
public class Transaction
{
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    private static final ThreadLocal<Transaction> THREAD_LOCAL_TRANSACTION = ThreadLocal.withInitial(Transaction::new);

    /**
     * 当前启动事务的程序编号
     */
    private long procedureId;
    private List<SavePoint> savePoints = new ArrayList<>();
    private Set<ITable> visitedTables = new HashSet<>();
    /**
     * 事务用到的锁的主键。这里保存的不是锁本身，而是锁的主键，用它可以查找到锁。
     */
    private Set<RecordKey> locks = new HashSet<>();
    private boolean readOnly = false;
    /**
     * 表示当前锁的获取顺序是不是正确（从大到小），如果不正确，后续就不能继续加锁了
     */
    private boolean lockOrderIsRight = true;

    private RecordKey lastLock;
    private RecordLocks recordLocks;

    public Transaction()
    {
        setRecordLocks(RecordLocks.getInstance());
    }

    public RecordKey getLastLock()
    {
        return lastLock;
    }

    public void setLastLock(RecordKey lastLock)
    {
        this.lastLock = lastLock;
    }

    public void setRecordLocks(RecordLocks recordLocks)
    {
        this.recordLocks = recordLocks;
    }

    public final void setProcedureId(long pId)
    {
        procedureId = pId;
    }

    public final boolean isTop()
    {
        return savePoints.isEmpty();
    }

    public final void visitTable(ITable table)
    {
        visitedTables.add(table);
    }

    private int lastSavePointIndex()
    {
        return savePoints.size() - 1;
    }

    /**
     * 从最近的存储点获取Log
     */
    public Log getLog(Field field)
    {
        if (readOnly)
        {
            throw new Error("[ocean]can not modify db on readonly mode");
        }
        return savePoints.get(lastSavePointIndex()).getLog(field);
    }

    public boolean addLog(Field field)
    {
        if (readOnly)
        {
            Log log = field.createLog();
            log.rollback();
            throw new Error("[ocean]can not modify db on readonly mode");
        }

        return savePoints.get(lastSavePointIndex()).addLog(field);
    }

    /**
     * 把Log添加到最近的存储点
     */
    public boolean addLog(Field field, Log log)
    {
        if (readOnly)
        {
            log.rollback();
            throw new Error("[ocean]can not modify db on readonly mode");
        }

        return savePoints.get(lastSavePointIndex()).addLog(field, log);
    }

    public final boolean addLock(RecordKey lockKey)
    {
        if (locks.contains(lockKey))
        {
            return false;
        }
        if (locks.isEmpty())
        {
            lockOrderIsRight = this.recordLocks.lockAndCheck(lockKey, procedureId);
        }
        else if (lockOrderIsRight)
        {
            this.recordLocks.checkAndLock(lockKey, procedureId);
        }
        else
        {
            throw new LockOrderException(lockKey);
        }
        locks.add(lockKey);
        return true;
    }

    public final void setReadOnly(boolean readOnly)
    {
        this.readOnly = readOnly;
    }

    /**
     * 所有存储点顺序提交
     */
    public final void commit()
    {
        this.savePoints.forEach(SavePoint::commit);
    }

    /**
     * 所有存储点逆序回滚
     */
    public final void rollback()
    {
        try
        {
            for (int i = lastSavePointIndex(); i >= 0; i--)
            {
                savePoints.get(i).rollback();
            }
        }
        catch (Throwable throwable)
        {
            LOGGER.error("transaction rollback error", throwable);
            Ocean.getInstance().triggerStopHook();
        }
    }

    /**
     * 回滚的方式是把序号i后面的保存点全部回滚并删除，包括序号i自身
     */
    public final void rollback(int i)
    {
        while (this.savePoints.size() >= i)
        {
            this.savePoints.remove(lastSavePointIndex()).rollback();
        }
    }

    /**
     * 增加一个新的存储点（SavePoint）
     */
    public final int beginSavePoint()
    {
        savePoints.add(new SavePoint());
        return savePoints.size();
    }

    public final int getSavePointSize()
    {
        return savePoints.size();
    }

    public final void notifyListeners()
    {
        Set<ITable> tables = new HashSet<>(visitedTables);
        tables.forEach(ITable::notifyListeners);
    }

    public final void finish(boolean commit)
    {
        try
        {
            if (commit)
            {
                for (ITable table : visitedTables)
                {
                    table.commit();
                }
            }
            else
            {
                for (ITable table : visitedTables)
                {
                    table.rollback();
                }
            }

        }
        catch (Throwable e)
        {
            LOGGER.error("transacton finish error", e);
        }
        finally
        {
            // 释放全部的锁
            locks.forEach(lockKey -> this.recordLocks.unlock(lockKey, procedureId));
            destroy();
        }
    }

    /**
     * 事务完成，销毁所有数据
     */
    final void destroy()
    {
        visitedTables.clear();
        savePoints.clear();
        locks.clear();
        readOnly = false;
        procedureId = 0;
        lockOrderIsRight = true;
        THREAD_LOCAL_TRANSACTION.remove();
    }

    public static Transaction begin()
    {
        return THREAD_LOCAL_TRANSACTION.get();
    }

    public static Transaction current()
    {
        Transaction transaction = THREAD_LOCAL_TRANSACTION.get();
        if (transaction.isTop())
        {
            throw new TransactionNotAvailableException("transaction not available, please use Procedure");
        }
        return transaction;
    }

    public static Transaction getCurrentTransaction()
    {
        Transaction transaction = THREAD_LOCAL_TRANSACTION.get();
        return transaction.isTop() ? null : transaction;
    }

    public static void setField(Object obj, Field field)
    {
        if (obj instanceof Bean)
        {
            Bean bean = (Bean)obj;
            Log log = bean.createFieldLog();
            bean.setField(field);
            Transaction.current().addLog(new Field(bean, "field"), log);
        }
    }

    public static void setFieldUnsafe(Object obj, Field field)
    {
        if (obj instanceof Bean)
        {
            Bean bean = (Bean)obj;
            Log log = bean.createFieldLog();
            bean.modifyFieldUnsafe(field);
            Transaction.current().addLog(new Field(bean, "field"), log);
        }
    }
}
