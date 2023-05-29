package sothoth.ocean.transaction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sothoth.ocean.util.ObjectPool;

import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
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

    public RecordLocks()
    {
        this(1024);
    }

    public RecordLocks(int segments)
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

    public LockStatus getLockStatus(RecordKey lockKey, long arg)
    {
        return segmentFor(lockKey.hashCode()).get(lockKey).getLockStatus(arg);
    }

    public void checkAndLock(RecordKey lockKey, long arg)
    {
        RecordLock lock = segmentFor(lockKey.hashCode()).get(lockKey);
        lock.checkAndLock(arg, lockKey);
    }

    public boolean lockAndCheck(RecordKey lockKey, long arg)
    {
        RecordLock lock = segmentFor(lockKey.hashCode()).get(lockKey);
        return lock.lockAndCheck(arg, lockKey);
    }

    public void unlock(RecordKey lockKey, long arg)
    {
        RecordLock lock = segmentFor(lockKey.hashCode()).get(lockKey);
        lock.unlock(arg);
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
        private final Deque<Long> waitingList = new LinkedList<>();

        private synchronized LockStatus getLockStatus(long arg)
        {
            if (waitingList.contains(arg))
            {
                if (!sync.isLocked())
                {
                    return LockStatus.ERROR;
                }
                return waitingList.peekFirst() == arg ? LockStatus.LOCK : LockStatus.WAITING;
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
                new RuntimeException(String.format("锁顺序错误 %s -> %s\r\n", lockKey.toString(), last.toString())).printStackTrace();
            }
        }

        public void checkAndLock(long arg, RecordKey lockKey)
        {
            // 这个arg不能比waitingList最后一个元素大，只能更小，然后arg放到列表的尾部，
            // 那就是说，waitingList从大到小排序了
            // 从应用层可以看出，arg是Procedure的编号，从零开始递增
            // arg是当前锁的拥有者，也就是哪个Procedure拥有锁
            synchronized (this)
            {
                if (!waitingList.isEmpty())
                {
                    if (ASCENDING ? arg < waitingList.peekLast() : arg > waitingList.peekLast())
                    {
                        throw new LockOrderException();
                    }
                }
                waitingList.addLast(arg);
            }

            checkLockSeq(lockKey);
            Transaction current = Transaction.getCurrentTransaction();
            if (current != null)
            {
                current.setLastLock(lockKey);
            }

            while (true)
            {
                try
                {
                    sync.lockInterruptibly();
                }
                catch (InterruptedException e)
                {
                    throw new OceanLockInterrupted(e);
                }
                synchronized (this)
                {
                    if (waitingList.peekFirst() == arg)
                    {
                        // 这里退出循环，sync锁没有释放，也就表示被调用者拥有了
                        break;
                    }
                }
                sync.unlock();
            }
        }

        /**
         * 先强制获取锁，然后返回获取锁的顺序是不是正确的。
         *
         * @param arg 锁的拥有者
         * @return waitingList的顺序是不是降序，true-是降序
         */
        public boolean lockAndCheck(long arg, RecordKey lockKey)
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
            {
                throw new OceanLockInterrupted(e);
            }
            synchronized (this)
            {
                boolean result = waitingList.isEmpty() || (ASCENDING ? arg < waitingList.peekFirst() : arg > waitingList.peekFirst());
                waitingList.addFirst(arg);
                return result;
            }
        }

        /**
         * 释放锁。按正常逻辑，此时waitingList的第一个元素应该就是arg
         *
         * @param arg 锁的拥有者
         */
        public void unlock(long arg)
        {
            synchronized (this)
            {
                if (waitingList.removeFirst() != arg)
                {
                    LOGGER.error("unlock error");
                    return;
                }
            }
            sync.unlock();
        }

        public synchronized void reset()
        {
            waitingList.clear();
        }
    }
}