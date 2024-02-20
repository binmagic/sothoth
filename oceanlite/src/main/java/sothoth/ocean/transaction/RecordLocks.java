package sothoth.ocean.transaction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.ocean.util.ObjectPool;

import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 管理全局所有的记录锁。 这些锁分成各个段（Segment）保存，避免严重的并发冲突，只在Segment内部需要加锁
 */
public final class RecordLocks
{
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    private static final RecordLocks INSTANCE = new RecordLocks();

    private static final int MAX_SEGMENTS = 1 << 16;

    private final int segmentShift;
    private final int segmentMask;
    private final Segment[] segments;
    private final LockPool lockPool = new LockPool(10000);

    public static RecordLocks getInstance()
    {
        return INSTANCE;
    }

    private RecordLocks()
    {
        this(1024);
    }

    private RecordLocks(int segments)
    {
        if (segments <= 0)
        {
            throw new IllegalArgumentException();
        }
        if (segments > MAX_SEGMENTS)
        {
            segments = MAX_SEGMENTS;
        }

        int i = 0;
        int j = 1;
        while (j < segments)
        {
            i++;
            j <<= 1;
        }
        this.segmentShift = 32 - i;
        this.segmentMask = j - 1;
        this.segments = Stream.generate(Segment::new).limit(j).toArray(Segment[]::new);
    }

    public LockStatus getLockStatus(RecordKey lockKey, long procedureId)
    {
        return segmentFor(lockKey.hashCode()).get(lockKey).getLockStatus(procedureId);
    }

    public void checkAndLock(RecordKey lockKey, long procedureId)
    {
        RecordLock lock = segmentFor(lockKey.hashCode()).get(lockKey);
        lock.checkAndLock(procedureId, lockKey);
    }

    public boolean lockAndCheck(RecordKey lockKey, long procedureId)
    {
        RecordLock lock = segmentFor(lockKey.hashCode()).get(lockKey);
        return lock.lockAndCheck(procedureId, lockKey);
    }

    public void unlock(RecordKey lockKey, long procedureId)
    {
        RecordLock lock = segmentFor(lockKey.hashCode()).get(lockKey);
        lock.unlock(procedureId);
    }

    /**
     * 把所有的锁（也就是RecordLock）放回对象池。当然必须确保没有任何线程正在使用锁，这需要调用者来保证
     */
    public void cleanup()
    {
        Arrays.stream(segments).forEach(Segment::cleanup);
    }

    private Segment segmentFor(int hashcode)
    {
        int i = hashcode;
        i += i << 15 ^ 0xFFFFCD7D;
        i ^= i >>> 10;
        i += i << 3;
        i ^= i >>> 6;
        i += (i << 2) + (i << 14);
        int j = i ^ i >>> 16;

        int k = j >>> this.segmentShift & this.segmentMask;
        return this.segments[k];
    }

    /**
     * 保存锁的分段
     * FIXME 如果把locksMap换成ConcurrentHashMap，是不是就不需要Segment了？
     */
    private static final class Segment
    {
        private final Map<RecordKey, RecordLock> locksMap = new HashMap<>();

        public synchronized RecordLock get(RecordKey key)
        {
            return locksMap.computeIfAbsent(key, k -> getInstance().lockPool.allocate());
        }

        /**
         * 把锁对象全部归还给对象池
         */
        public synchronized void cleanup()
        {
            locksMap.values().forEach(getInstance().lockPool::recycle);
            locksMap.clear();
        }
    }

    private static final class LockPool extends ObjectPool<RecordLock>
    {
        LockPool(int capacity)
        {
            super(capacity);
        }

        @Override
        protected RecordLock createObject()
        {
            return new RecordLock();
        }

        @Override
        protected void initObject(RecordLock lock)
        {
            lock.reset();
        }
    }

    public static final boolean ASCENDING = true;

    private static final class RecordLock
    {
        private final ReentrantLock sync = new ReentrantLock(true);
        // FIXME waitingList里元素的大小是什么含义？
        // waitingList字段中的元素表示锁的拥有者的编号，这个编号是一个自增的id
        // 1.这意味着，在`checkAndLock`方法中，如果`waitingList`不为空，那么会检查传入的锁拥有者编号是否小于（或大于）`waitingList`中的最后一个元素。
        // 如果是，则会抛出一个异常，表示获取锁的顺序错误，有死锁风险。如果不是，则将传入的锁拥有者编号添加到`waitingList`的末尾。
        // 2.在`lockAndCheck`方法中，如果`waitingList`为空，或者传入的锁拥有者编号小于（或大于）`waitingList`中的第一个元素，则返回true。
        // 然后，将传入的锁拥有者编号添加到`waitingList`的开头。
        private final Deque<Long> waitingList = new LinkedList<>();
        private final Deque<String> stackList = new LinkedList<>();

        private synchronized LockStatus getLockStatus(long procedureId)
        {
            if (waitingList.contains(procedureId))
            {
                if (!sync.isLocked())
                {
                    return LockStatus.ERROR;
                }
                return waitingList.peekFirst() == procedureId ? LockStatus.LOCK : LockStatus.WAITING;
            }
            return LockStatus.UNLOCK;
        }

        private void checkLockSeq(RecordKey lockKey)
        {
            if (sync.isHeldByCurrentThread())
            {
                return;
            }
            Transaction t = Transaction.getCurrentTransaction();
            if (t == null)
            {
                return;
            }
            RecordKey last = t.getLastLock();
            if (last == null)
            {
                return;
            }
            if (lockKey.compareTo(last) < 0)
            {
                IllegalStateException e = new IllegalStateException();
                LOGGER.warn(String.format("锁顺序错误, 正确顺序应该为：%s -> %s\r\n", lockKey, last), e);
            }
        }

        public void checkAndLock(long procedureId, RecordKey lockKey)
        {
            synchronized (this)
            {
                if (!waitingList.isEmpty())
                {
                    // procedureId是Procedure的编号，从零开始递增。传入的procedureId是当前锁的拥有者，也就是哪个Procedure拥有锁
                    // 检查传入的锁拥有者编号是否小于（或大于）waitingList中的最后一个元素。
                    // 如果是，则会抛出一个异常。这意味着，在这段代码中，所有线程都必须按照相同的顺序请求锁，以此避免死锁。
                    // 例如：如果`waitingList`是升序排列，那么当一个新的Procedure请求获取锁时，它只需要检查它的标识是否小于`waitingList`中的最后一个元素。
                    // 如果小于，则表示存在循环等待的可能性，可以触发死锁检测和处理机制。
                    if (ASCENDING ? procedureId < waitingList.peekLast() : procedureId > waitingList.peekLast())
                    {
                        LOGGER.warn(String.format("redo, waiting stacks: %s, current stack: %s", trimStackList(), getSimpleStackStrace()));
                        throw new LockOrderException();
                    }
                }
                waitingList.addLast(procedureId);
                stackList.add(getSimpleStackStrace());
            }

            if (LockOrderChecker.INSTANCE.isCheckLockOrder())
            {
                checkLockSeq(lockKey);
                Transaction current = Transaction.getCurrentTransaction();
                if (current != null)
                {
                    current.setLastLock(lockKey);
                }
            }

            while (true)
            {
                try
                {
                    sync.lockInterruptibly();
                }
                catch (InterruptedException e)
                {   //死锁被打断，redo
                    throw new LockOrderException();
                }
                synchronized (this)
                {
                    if (waitingList.peekFirst() == procedureId)
                    {
                        // 这里退出循环，sync锁没有释放，也就表示被调用者拥有了
                        break;
                    }
                }
                sync.unlock();
            }
        }

        Collection<String> trimStackList()
        {
            int maxSize = 1;
            if (stackList.size() > maxSize)
            {
                return stackList.stream().limit(maxSize).collect(Collectors.toList());
            }
            return stackList;
        }

        public String getSimpleStackStrace()
        {
            List<StackWalker.StackFrame> list = StackWalker.getInstance(StackWalker.Option.SHOW_HIDDEN_FRAMES).walk(s -> s.collect(Collectors.toList()));
            int end = 0;
            for (int i = list.size() - 1; i >= 0; i--)
            {
                StackWalker.StackFrame frame = list.get(i);
                if (frame.getClassName().equals("sothoth.ocean.Procedure") && frame.getMethodName().equals("call"))
                {
                    end = i - 1;
                    break;
                }
            }
            int start = 0;
            for (int i = 0; i < list.size(); i++)
            {
                StackWalker.StackFrame frame = list.get(i);
                if (frame.getClassName().equals("sothoth.ocean.tablemodel.OceanTable"))
                {
                    start = i + 2;
                    break;
                }
            }

            if (end > start && start > 0)
            {
                StringBuilder stringBuilder = new StringBuilder(128);
                for (int i = end; i >= start; i--)
                {
                    StackWalker.StackFrame frame = list.get(i);
                    stringBuilder.append(frame.getClassName()).append(",").append(frame.getMethodName()).append(":").append(frame.getLineNumber());
                    if (i > start)
                    {
                        stringBuilder.append("->");
                    }
                }
                return stringBuilder.toString();
            }

            return "";
        }

        /**
         * 先强制获取锁，然后返回获取锁的顺序是不是正确的。
         *
         * @param procedureId 锁的拥有者
         */
        public boolean lockAndCheck(long procedureId, RecordKey lockKey)
        {
            try
            {
                Transaction current = Transaction.getCurrentTransaction();
                if (current != null)
                {
                    current.setLastLock(lockKey);
                }
                sync.lockInterruptibly();
            }
            catch (InterruptedException e)
            {   //死锁被打断，redo
                throw new LockOrderException();
            }
            synchronized (this)
            {
                boolean result = waitingList.isEmpty() || (ASCENDING ? procedureId < waitingList.peekFirst() : procedureId > waitingList.peekFirst());
                waitingList.addFirst(procedureId);
                stackList.add(getSimpleStackStrace());
                if (!result)
                {
                    LOGGER.warn(String.format("maybe redo, waiting stack: %s, current stack: %s", trimStackList(), getSimpleStackStrace()));
                }
                return result;
            }
        }

        /**
         * 释放锁。按正常逻辑，此时waitingList的第一个元素应该就是参数传入的procedureId
         *
         * @param procedureId 锁的拥有者
         */
        public void unlock(long procedureId)
        {
            synchronized (this)
            {
                if (waitingList.removeFirst() != procedureId)
                {
                    LOGGER.error("unlock error");
                    return;
                }
                stackList.removeFirst();
            }
            sync.unlock();
        }

        public synchronized void reset()
        {
            waitingList.clear();
            stackList.clear();
        }
    }
}