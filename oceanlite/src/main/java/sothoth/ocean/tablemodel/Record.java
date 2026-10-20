package sothoth.ocean.tablemodel;

import meta.common.io.Octets;
import meta.common.util.TimeUtils;
import org.apache.commons.collections4.trie.PatriciaTrie;
import sothoth.ocean.base.Bean;
import sothoth.ocean.base.Change;
import sothoth.ocean.base.DbState;
import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;
import sothoth.ocean.base.LogNotify;
import sothoth.ocean.base.WithID;
import sothoth.ocean.base.change.MapChange;
import sothoth.ocean.db.mongodb.KeyValueWrapper;
import sothoth.ocean.transaction.Transaction;
import sothoth.ocean.transaction.log.BasicLog;
import sothoth.ocean.transaction.log.LogList;
import sothoth.ocean.transaction.log.LogMap;
import sothoth.ocean.transaction.log.LogSet;

import java.util.HashMap;
import java.util.Map;

/**
 * [INPUT]: 依赖 Table 的表元信息与监听器、Transaction 记 Log、base.change 的 Change/MapChange 表达字段级差异、transaction.log 的 LogList/LogMap/LogSet
 * [OUTPUT]: 对外提供 value/state/dbState 的读写、duplicate() 快照、changedFields 的字段级变更追踪、State 枚举（NO_CHANGE/ADD/REPLACE/REMOVE/CHANGE）
 * [POS]: 缓存里的一条记录及其事务状态。State 驱动 Table.commit() 时走 putRecord 还是 removeRecord；
 *        changedFields 支撑 MongoDB 的列级更新，避免整条记录回写；dbState 决定落盘用 insert 还是 update/upsert
 * [PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */
public final class Record<K, V> extends Bean
{
    final Table<K, V> table;
    final K key;
    private V value;
    private State state;
    /**
     * 是不是新记录取决于主键key是否已经存在于数据库，与State无关
     */
    private DbState dbState;

    private Map<String, Change> changes;

    private PatriciaTrie<Object> changedFields = new PatriciaTrie<>();

    private long lastUptime;

    public Record(Table<K, V> table, K key, V value, DbState dbState)
    {
        this(table, key, value, dbState, State.NO_CHANGE);
    }

    public Record(Table<K, V> table, K key, V value, DbState dbState, State state)
    {
        this.table = table;
        this.key = key;
        this.value = value;
        this.dbState = dbState;
        this.state = state;

        if (value instanceof Bean)
        {
            ((Bean)value).setField(new Field(this, "value"));
        }
        if (value instanceof WithID)
        {
            ((WithID)value).initTableKey__(key);
        }
        if (state == Record.State.ADD)
        {
            lastUptime = TimeUtils.timeMills();
        }
    }

    /**
     * 把当前记录复制一份。 复制的方法是先查找原始的二进制数据，再根据二进制数据反序列化一个Value的实例，最后创建一份新的Record。 新的Record与当前Record公用Table和Key，但是Value是不同的对象。
     */
    public Record<K, V> duplicate()
    {
        Octets oc = table.marshalValue(value);
        V copy = table.unmarshalValue(oc);
        return new Record<>(table, key, copy, DbState.EXIST);//DbState == NOT_EXIST时， 此记录处于即将flush状态, 直接帮忙改下状态
    }

    public Table<K, V> getTable()
    {
        return table;
    }

    public K getKey()
    {
        return key;
    }

    public V getValue()
    {
        return value;
    }

    public DbState getDbState()
    {
        return dbState;
    }

    public void setDbState(DbState dbState)
    {
        this.dbState = dbState;
    }

    public State getState()
    {
        return state;
    }

    public V removeValue()
    {
        if (value == null)
        {
            return null;
        }

        V v = value;
        Transaction.setField(v, null);
        // FIXME Record里并没有叫valueref的变量，这怎么解释呢？
        Transaction.current().addLog(new Field(this, "valueref"), new SetValueLog());
        value = null;
        return v;
    }

    public V setValue(V v)
    {
        V old = value;
        if (v == old)
        {
            return null;
        }

        if (old != null)
        {
            Transaction.setField(old, null);
        }

        if (v != null)
        {
            Transaction.setField(v, new Field(this, "value"));
        }

        Transaction.current().addLog(new Field(this, "valueref"), new SetValueLog());
        value = v;
        return old;
    }

    public void setState(State s)
    {
        if (s == state)
        {
            return;
        }

        Transaction.current().addLog(new Field(this, "state"), new SetStateLog());
        state = s;
    }

    public void setStateNoLog(State s)
    {
        state = s;
    }

    void notifyListeners()
    {
        if (this.state == State.NO_CHANGE)
        {
            return;
        }

        ListenerMap<K, V> listeners = table.listeners;
        switch (this.state)
        {
            case ADD:
                listeners.notifyAdd(this);
                break;

            case REMOVE:
                listeners.notifyRemove(this);
                break;

            case REPLACE:
                listeners.notifyReplace(this);
                break;

            case CHANGE:
                listeners.notifyChange(this);

                Map<String, Change> allChanges = changes;
                changes = null;
                for (Map.Entry<String, Change> entry : allChanges.entrySet())
                {
                    listeners.notifyFieldChange(this, entry.getKey(), entry.getValue());
                }
                break;

            default:
                break;
        }
    }

    @Override
    protected void notifyLog(LogNotify notify)
    {
        lastUptime = TimeUtils.timeMills();
        if (state == State.REMOVE || state == State.ADD || state == State.REPLACE)
        {
            return;
        }

        if (state == State.NO_CHANGE)
        {
            setStateNoLog(State.CHANGE);
        }

        recordChangeFields(notify);

        if (table.haveListener())
        {
            notify.pop();
            String fieldName = notify.last().getFieldName();
            getChange(fieldName).collect(notify);
        }
    }

    private void recordChangeFields(LogNotify notify)
    {
        if (!dbState.equals(DbState.EXIST))
        {
            return;
        }
        StringBuilder builder = new StringBuilder();
        for (int i = notify.getPath().size() - 2; i >= 0; i--)
        {
            Field f = notify.getPath().get(i);
            builder.append(f.getFieldName());
            if (f.getExtra() != null)
            {
                builder.append(".").append(f.getExtra());
            }
            if (i != 0)
            {
                builder.append(".");
            }
        }
        String trace = builder.toString();

        Log log = notify.getLog();
        if (log instanceof BasicLog)
        {
            BasicLog<?> basicLog = (BasicLog<?>)log;

            if (basicLog.getNewValue() != null)
            {
                changedFields.put(trace, basicLog.getNewValue());
            }
        }
        else if (log instanceof LogMap.MapLog)
        {
            LogMap<?, ?>.MapLog mapLog = (LogMap<?, ?>.MapLog)log;

            MapChange<?, ?> mapChange = (MapChange<?, ?>)(mapLog.getChange());
            if (changedFields.putIfAbsent(trace, new MapChangeMerger(mapChange)) != null)
            {
                ((MapChangeMerger)(changedFields.get(trace))).merge(mapChange);
            }
        }
        else if (log instanceof LogList.ListLog)
        {
            changedFields.put(trace, ((LogList<?>.ListLog)log).getWrapped());
        }
        else if (log instanceof LogSet.SetLog)
        {
            changedFields.put(trace, ((LogSet<?>.SetLog)log).getWrapped());
        }
    }

    @Override
    public Map<String, Change> initChanges()
    {
        throw new UnsupportedOperationException();
    }

    private Change getChange(String fieldName)
    {
        Change change = changes().get(fieldName);
        if (change == null)
        {
            change = getInitialChange(fieldName);
            changes.put(fieldName, change);
        }
        return change;
    }

    private Map<String, Change> changes()
    {
        if (this.changes == null)
        {
            this.changes = new HashMap<>();
        }
        return this.changes;
    }

    private Change getInitialChange(String fieldName)
    {
        return initialChanges().get(fieldName).newInstance();
    }

    private Map<String, Change> initialChanges()
    {
        if (table.initialChanges == null && value instanceof Bean)
        {
            table.initialChanges = ((Bean)value).initChanges();
        }
        if (table.initialChanges == null && value instanceof KeyValueWrapper && ((KeyValueWrapper<?, ?, ?>)value).value instanceof Bean)
        {
            table.initialChanges = ((Bean)((KeyValueWrapper<?, ?, ?>)value).value).initChanges();
        }
        return table.initialChanges;
    }

    public enum State
    {
        NO_CHANGE,
        ADD,
        REPLACE,
        REMOVE,
        CHANGE;
    }

    /**
     * 把旧的value保存起来，用于回滚
     */
    private final class SetValueLog implements Log
    {
        private final V old;

        SetValueLog()
        {
            old = value;
        }

        @Override
        public void commit()
        {
        }

        @Override
        public void rollback()
        {
            value = old;
        }

        @Override
        public Change getChange()
        {
            return null;
        }
    }

    /**
     * 把旧的State保存起来用于回滚
     */
    private final class SetStateLog implements Log
    {
        private final State old;

        SetStateLog()
        {
            old = state;
        }

        @Override
        public void commit()
        {
        }

        @Override
        public void rollback()
        {
            state = old;
        }

        @Override
        public Change getChange()
        {
            return null;
        }
    }

    public PatriciaTrie<Object> getChangedFields()
    {
        return changedFields;
    }

    public void resetChangedFields()
    {
        this.changedFields = new PatriciaTrie<>();
    }

    public long getLastUptime()
    {
        return lastUptime;
    }
}
