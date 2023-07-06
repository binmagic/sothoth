package sothoth.ocean.base;

import meta.common.io.Marshal;
import meta.common.io.Octets;

import java.util.Map;

public abstract class Bean implements Marshal
{
    protected transient Field field;
    final transient int hash = super.hashCode();

    public Bean()
    {
    }

    public Bean(Field field)
    {
        this.field = field;
    }

    public Bean(Bean parent, String fieldName)
    {
        field = new Field(parent, fieldName);
    }

    public Bean(Bean parent, String fieldName, Object extra)
    {
        field = new Field(parent, fieldName, extra);
    }

    public final void setField(Field field)
    {
        if (field == null && this.field == null)
        {
            throw new RuntimeException("[ocean]bean not owned by field already");
        }

        if (field != null && this.field != null)
        {
            throw new RuntimeException("[ocean]bean owned by field already");
        }
        this.field = field;
    }

    public final boolean hasField()
    {
        return field != null;
    }

    public final void modifyFieldUnsafe(Field field)
    {
        this.field = field;
    }

    @Override
    public Octets marshal(Octets oc)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public Octets unmarshal(Octets oc)
    {
        throw new UnsupportedOperationException();
    }

    public Bean copy()
    {
        throw new UnsupportedOperationException();
    }

    protected void notifyLog(LogNotify notify)
    {
        if (field != null)
        {
            field.getParent().notifyLog(notify.push(field));
        }
    }

    public Map<String, Change> initChanges()
    {
        return null;
    }

    public Log createFieldLog()
    {
        return new FieldLog();
    }

    protected static <T extends Bean> T initField(T bean, Bean parent, String fieldName, Object extra)
    {
        if (bean.field != null)
        {
            throw new RuntimeException("[ocean]field not null when init");
        }
        bean.field = new Field(parent, fieldName, extra);
        return bean;
    }

    private final class FieldLog implements Log
    {
        private final Field old;

        FieldLog()
        {
            old = field;
        }

        @Override
        public void commit()
        {
        }

        @Override
        public Change getChange()
        {
            return null;
        }

        @Override
        public void rollback()
        {
            field = old;
        }
    }
}
