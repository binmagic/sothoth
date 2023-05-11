package sothoth.ocean.tablemodel;

import meta.common.io.Octets;
import sothoth.ocean.base.Utils;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public abstract class MemoryTable<K, V> extends Table<K, V>
{
    private final ConcurrentHashMap<K, Record<K, V>> data;
    private AtomicLong nextKey;

    protected MemoryTable(int id, String name, String lockName)
    {
        super(id, name, lockName);
        this.data = Utils.newConcurrentHashMap();
        this.nextKey = new AtomicLong(this.tableManager.getDatabaseId());
    }

    @Override
    public Long nextKey()
    {
        return nextKey.addAndGet(4096);
    }

    @Override
    protected Record<K, V> findRecord(K key, boolean withLock, RecordDbState recordDbState)
    {
        return data.get(key);
    }

    @Override
    protected Record<K, V> findRecordInCache(K key)
    {
        return data.get(key);
    }

    @Override
    protected void removeRecord(K key)
    {
        data.remove(key);
    }

    @Override
    protected void putRecord(Record<K, V> record)
    {
        data.put(record.getKey(), record);
    }

    @Override
    public Octets marshalValue(V value)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public K unmarshalKey(Octets oc)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public V unmarshalValue(Octets oc)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public void flush() throws Exception
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public Octets marshalKey(K key)
    {
        return null;
    }
}
