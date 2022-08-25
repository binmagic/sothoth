package sothoth.ocean.transaction.log;

import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;
import sothoth.ocean.base.change.BasicChange;

public abstract class BasicLog<T> implements Log
{
    protected final Field field;
    protected final T old;

    protected BasicLog(Field field, T old)
    {
        this.field = field;
        this.old = old;
    }

    public final T getOld()
    {
        return old;
    }

    public final void commit()
    {
        field.notifyLog(this);
    }

    public final BasicChange<T> getChange()
    {
        return new BasicChange<T>(old);
    }
}
