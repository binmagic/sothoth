package sothoth.ocean.tablemodel;

import meta.common.io.Octets;
import sothoth.ocean.base.Bean;
import sothoth.ocean.base.Change;
import sothoth.ocean.base.DbState;
import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;
import sothoth.ocean.base.LogNotify;
import sothoth.ocean.base.WithID;
import sothoth.ocean.transaction.Transaction;

import java.util.HashMap;
import java.util.Map;

/**
 * 记录表示保存在Table里的数据，以及数据的状态信息和数据发生的修改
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
            ((WithID)value).initId(key);
        }
    }

    /**
     * 把当前记录复制一份。 复制的方法是先查找原始的二进制数据，再根据二进制数据反序列化一个Value的实例，最后创建一份新的Record。 新的Record与当前Record公用Table和Key，但是Value是不同的对象。
     */
    public Record<K, V> duplicate()
    {
        Octets oc = table.marshalValue(value);
        V copy = table.unmarshalValue(oc);
        return new Record<>(table, key, copy, dbState);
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
        if (state == State.REMOVE || state == State.ADD || state == State.REPLACE)
        {
            return;
        }

        if (state == State.NO_CHANGE)
        {
            setStateNoLog(State.CHANGE);
        }

        if (table.haveListener())
        {
            notify.pop();
            String fieldName = notify.last().getFieldName();
            getChange(fieldName).collect(notify);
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
        return table.initialChanges;
    }

    public enum State
    {
        NO_CHANGE, ADD, REPLACE, REMOVE, CHANGE;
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
}
