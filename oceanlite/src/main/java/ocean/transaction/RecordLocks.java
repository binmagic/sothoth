package ocean.transaction;

import ocean.util.ObjectPool;
import org.apache.log4j.Logger;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 管理全局所有的记录锁。 这些锁分成各个段（Segment）保存，避免严重的并发冲突，只在Segment内部需要加锁
 */
public final class RecordLocks
{
    @SuppressWarnings("checkstyle:ConstantName")
    private static final Logger logger = Logger.getLogger("ocean");
    public static final RecordLocks INS = new RecordLocks();

    private static final int MAX_SEGMENTS = 1 << 16;

    private final int segmentShift;
    private final int segmentMask;
    private Segment[] segments;
    private LockPool lockPool = new LockPool(10000);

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
        this.segments = new Segment[j];
        for (int k = 0; k < this.segments.length; k++)
        {
            this.segments[k] = new Segment();
        }
    }

    public void checkAndLock(RecordKey lockKey, long arg)
    {
        Lock lock = segmentFor(lockKey.hashCode()).get(lockKey);
        lock.checkAndLock(arg);
    }

    public boolean lockAndCheck(RecordKey lockKey, long arg)
    {
        Lock lock = segmentFor(lockKey.hashCode()).get(lockKey);
        return lock.lockAndCheck(arg);
    }

    public void unlock(RecordKey lockKey, long arg)
    {
        Lock lock = segmentFor(lockKey.hashCode()).get(lockKey);
        lock.unlock(arg);
    }

    public void cleanup()
    {
        for (Segment segment : segments)
        {
            segment.cleanup();
        }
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
     */
    private static final class Segment
    {
        private final HashMap<RecordKey, Lock> locksMap;
        private final ReentrantLock sync = new ReentrantLock();

        Segment()
        {
            this.locksMap = new LinkedHashMap<>();
        }

        public Lock get(RecordKey key)
        {
            sync.lock();
            try
            {
                Lock lock = locksMap.get(key);
                if (lock == null)
                {
                    lock = INS.lockPool.allocate();
                    locksMap.put(key, lock);
                }

                return lock;
            }
            finally
            {
                sync.unlock();
            }
        }

        public void cleanup()
        {
            sync.lock();
            try
            {
                Collection<Lock> values = locksMap.values();
                for (Lock lock : values)
                {
                    INS.lockPool.recycle(lock);
                }

                locksMap.clear();
            }
            finally
            {
                sync.unlock();
            }
        }
    }

    private static final class LockPool extends ObjectPool<Lock>
    {
        LockPool(int capacity)
        {
            super(capacity);
        }

        @Override
        protected Lock createObject()
        {
            return new Lock();
        }

        @Override
        protected void initObject(Lock obj)
        {
            obj.reset();
        }
    }

    private static final class Lock
    {
        private final ReentrantLock sync = new ReentrantLock(true);
        private final LinkedList<Long> waittingList = new LinkedList<>();

        public void checkAndLock(long arg)
        {
            synchronized (this)
            {
                if (waittingList.size() > 0)
                {
                    long tail = waittingList.peekLast();
                    if (arg > tail)
                    {
                        throw new LockOrderException();
                    }
                }

                waittingList.addLast(arg);
            }

            while (true)
            {
                sync.lock();

                synchronized (this)
                {
                    if (waittingList.peekFirst() == arg)
                    {
                        break;
                    }
                }

                sync.unlock();
            }
        }

        public boolean lockAndCheck(long arg)
        {
            sync.lock();

            synchronized (this)
            {
                if (waittingList.size() == 0)
                {
                    waittingList.addFirst(arg);
                    return true;
                }

                long head = waittingList.peekFirst();
                waittingList.addFirst(arg);
                return arg > head;
            }
        }

        public void unlock(long arg)
        {
            synchronized (this)
            {
                if (waittingList.removeFirst() != arg)
                {
                    logger.error("unlock error");
                    return;
                }
            }

            sync.unlock();
        }

        public void reset()
        {
            synchronized (this)
            {
                waittingList.clear();
            }
        }
    }
}