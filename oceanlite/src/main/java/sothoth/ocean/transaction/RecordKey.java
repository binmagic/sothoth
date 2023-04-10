package sothoth.ocean.transaction;

/**
 * 这是锁对象的Key，用这个key可以在RecordLocks里获取锁
 * <br>
 * 这个锁对象Key又是根据Record里的key生成的。
 */
public final class RecordKey implements Comparable<RecordKey>
{
    /**
     * 它不是锁的唯一编号，它更接近于锁的类型，它是从锁的名称转化而来的
     */
    private final int id;
    /**
     * 这是Record里的key?
     */
    private final Object key;

    private final int hashcode;

    public RecordKey(int id, Object key)
    {
        this.id = id;
        this.key = key;

        int h = this.key.hashCode();
        this.hashcode = id ^ h;
    }

    public int getId()
    {
        return this.id;
    }

    public Object getKey()
    {
        return this.key;
    }

    @Override
    public int compareTo(RecordKey other)
    {
        if (this.id < other.id)
        {
            return -1;
        }

        if (this.id > other.id)
        {
            return 1;
        }

        @SuppressWarnings("unchecked") Comparable<Object> keyObj = (Comparable<Object>)this.key;
        return keyObj.compareTo(other.key);
    }

    @Override
    public boolean equals(Object other)
    {
        if (this == other)
        {
            return true;
        }

        if (other instanceof RecordKey)
        {
            RecordKey lock = (RecordKey)other;
            return this.id == lock.id && (this.key.equals(lock.key));
        }

        return false;
    }

    @Override
    public int hashCode()
    {
        return this.hashcode;
    }

    @Override
    public String toString()
    {
        return key.toString() + "@" + LockOrderChecker.INSTANCE.getLockNameById(id);
    }
}
