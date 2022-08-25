package sothoth.ocean.tablemodel;

import sothoth.ocean.base.Bean;
import sothoth.ocean.base.Change;
import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;
import sothoth.ocean.transaction.Transaction;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * 该类以ThreadLocal的形式被使用，所以整体是线程安全的
 */
final class TableLocalCache<K, V> extends Bean
{
    /**
     * 累计修改次数
     */
    private int modify = 0;
    /**
     * 处理事务时涉及到的Record
     */
    private final Map<K, Record<K, V>> cached;
    /**
     * 处理事务时被修改的Record的原始值
     */
    private final Map<K, V> old;

    TableLocalCache()
    {
        cached = new HashMap<>();
        old = new HashMap<>();
    }

    Record<K, V> get(K key)
    {
        return cached.get(key);
    }

    Collection<Record<K, V>> getAllRecords()
    {
        return cached.values();
    }

    /**
     * 添加Record
     */
    void put(Record<K, V> record, boolean log)
    {
        if (cached.put(record.key, record) != null)
        {
            throw new RuntimeException("[ocean]record exist already");
        }

        if (log)
        {
            Field field = new Field(this, "cached", ++modify);
            Transaction.current().addLog(field, new PutCachedLog(record.key));
        }
    }

    /**
     * 删除Record
     */
    void remove(K key)
    {
        Record<K, V> record = cached.remove(key);
        if (record != null)
        {
            Field field = new Field(this, "cached", ++modify);
            Transaction.current().addLog(field, new RemoveCachedLog(record));
        }
    }

    /**
     * 添加(K，V)对。为什么叫Old呢？
     */
    void addOld(K key, V value)
    {
        if (old.containsKey(key))
        {
            return;
        }

        old.put(key, value);

        Transaction.current().addLog(new Field(this, "old", ++modify), new AddOldLog(key));
    }

    private final class PutCachedLog implements Log
    {
        private final K key;

        PutCachedLog(K key)
        {
            this.key = key;
        }

        @Override
        public void commit()
        {
        }

        @Override
        public void rollback()
        {
            cached.remove(key);
        }

        @Override
        public Change getChange()
        {
            return null;
        }
    }

    private final class RemoveCachedLog implements Log
    {
        private final Record<K, V> record;

        RemoveCachedLog(Record<K, V> record)
        {
            this.record = record;
        }

        @Override
        public void commit()
        {
        }

        @Override
        public void rollback()
        {
            cached.put(record.getKey(), record);
        }

        @Override
        public Change getChange()
        {
            return null;
        }
    }

    private final class AddOldLog implements Log
    {
        private final K key;

        AddOldLog(K key)
        {
            this.key = key;
        }

        @Override
        public void commit()
        {
        }

        @Override
        public void rollback()
        {
            old.remove(key);
        }

        @Override
        public Change getChange()
        {
            return null;
        }
    }
}
