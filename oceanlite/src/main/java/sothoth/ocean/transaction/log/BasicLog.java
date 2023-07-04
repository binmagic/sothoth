package sothoth.ocean.transaction.log;

import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;
import sothoth.ocean.base.change.BasicChange;

public abstract class BasicLog<T> implements Log
{
    protected final Field field;
    protected final T old;

    protected T newValue;

    protected BasicLog(Field field, T old, T newValue)
    {
        this.field = field;
        this.old = old;
        this.newValue = newValue;
    }

    protected BasicLog(Field field, T old)
    {
        this.field = field;
        this.old = old;
        this.newValue = null;
    }

    public final T getOld()
    {
        return old;
    }

    @Override
    public final void commit()
    {
        field.notifyLog(this);
    }

    @Override
    public final BasicChange<T> getChange()
    {
        return new BasicChange<T>(old);
    }

    public Field getField()
    {
        return field;
    }

    public T getNewValue()
    {
        return newValue;
    }

    public void merge(BasicLog<T> log)
    {
        this.newValue = log.getNewValue();
    }
}
