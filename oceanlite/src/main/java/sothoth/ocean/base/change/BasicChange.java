package sothoth.ocean.base.change;

import sothoth.ocean.base.Change;
import sothoth.ocean.base.LogNotify;

public final class BasicChange<T> extends Change
{
    private T old;

    public BasicChange()
    {
    }

    public BasicChange(T old)
    {
        this.old = old;
    }

    public T getOld()
    {
        return old;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void collect(LogNotify logNotify)
    {
        if (old == null)
        {
            old = ((BasicChange<T>)logNotify.getChange()).getOld();
        }
    }

    @Override
    public Change newInstance()
    {
        return new BasicChange<T>();
    }
}
