package sothoth.ocean.util;

import java.util.LinkedList;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

public abstract class ObjectPool<T>
{
    private static final int DEFAULT_LOCAL_POOL_CAPACITY = 256;

    private final int globalPoolCapacity;
    private final int localPoolCapacity;
    private final ThreadLocal<LinkedList<T>> localPool;
    private final AtomicInteger globalPoolSize;
    private final ConcurrentLinkedQueue<T> globalPool;

    public ObjectPool()
    {
        this(Integer.MAX_VALUE, DEFAULT_LOCAL_POOL_CAPACITY);
    }

    public ObjectPool(int globalPoolCapacity)
    {
        this(globalPoolCapacity, DEFAULT_LOCAL_POOL_CAPACITY);
    }

    public ObjectPool(int globalPoolCapacity, int localPoolCapacity)
    {
        this.globalPoolCapacity = globalPoolCapacity;
        this.localPoolCapacity = localPoolCapacity;
        this.localPool = ThreadLocal.withInitial(LinkedList::new);

        this.globalPoolSize = new AtomicInteger(0);
        this.globalPool = new ConcurrentLinkedQueue<>();
    }

    public final T allocate()
    {
        LinkedList<T> local = localPool.get();
        if (local.isEmpty())
        {
            int num = localPoolCapacity;
            while (num > 0)
            {
                T obj = globalPool.poll();
                if (obj == null)
                {
                    break;
                }

                local.add(obj);
                --num;
            }
        }

        T obj = local.pollFirst();
        if (obj == null)
        {
            obj = createObject();
        }

        initObject(obj);
        return obj;
    }

    public final void recycle(T obj)
    {
        LinkedList<T> local = localPool.get();
        if (local.size() < 2 * localPoolCapacity)
        {
            local.add(obj);
            return;
        }

        int num = local.size() - localPoolCapacity;
        if (globalPoolSize.getAndAdd(num) > globalPoolCapacity)
        {
            globalPoolSize.addAndGet(-num);
            return;
        }

        while (num-- > 0)
        {
            globalPool.add(local.removeFirst());
        }
    }

    protected abstract T createObject();

    protected abstract void initObject(T obj);
}
