package common;

import java.util.concurrent.atomic.AtomicLong;

public class ObjectPool<T>
{
    private final int poolCapacity;
    private final AtomicLong poolSize;
    private final BlockingArrayQueue<T> pool;

    // stat
    private final AtomicLong totalNum;
    private final AtomicLong missNum;

    public ObjectPool()
    {
        this(512);
    }

    public ObjectPool(int globalPoolCapacity)
    {
        this(globalPoolCapacity, false);
    }

    public ObjectPool(int globalPoolCapacity, boolean stat)
    {
        this.poolCapacity = globalPoolCapacity;
        this.poolSize = new AtomicLong(0);
        this.pool = new BlockingArrayQueue<T>(globalPoolCapacity);
        if (stat)
        {
            totalNum = new AtomicLong(0);
            missNum = new AtomicLong(0);
        }
        else
        {
            totalNum = null;
            missNum = null;
        }
    }

    public T allocate()
    {
        if (totalNum != null)
        {
            totalNum.incrementAndGet();
        }

        T obj = pool.poll();
        if (obj == null)
        {
            if (missNum != null)
            {
                missNum.incrementAndGet();
            }

            obj = createObject();
        }
        else
        {
            poolSize.decrementAndGet();
        }
        initObject(obj);
        return obj;
    }

    public void recycle(T obj)
    {
        if (poolSize.incrementAndGet() > poolCapacity)
        {
            poolSize.decrementAndGet();
            return;
        }

        pool.offer(obj);
    }

    protected T createObject()
    {
        return null;
    }

    protected void initObject(T obj)
    {
    }

    public String getStatInfo()
    {
        if (totalNum == null || totalNum.compareAndSet(0, 0))
        {
            return "{}";
        }

        long total = totalNum.get();
        long miss = missNum.get();
        long hit = total - miss;
        return String.format("{size=%d,total=%d,miss=%d,hit=%d,hit_percent=%.4f}", poolSize.get(), total, miss, hit, hit * 100f / total);
    }
}
