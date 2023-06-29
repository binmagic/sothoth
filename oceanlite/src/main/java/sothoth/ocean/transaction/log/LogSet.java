package sothoth.ocean.transaction.log;

import sothoth.ocean.base.Change;
import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;
import sothoth.ocean.base.change.SetChange;
import sothoth.ocean.transaction.Transaction;

import java.util.Collection;
import java.util.Iterator;
import java.util.Objects;
import java.util.Set;

/**
 * 猜想：当一个Field的数据类型是Set的时候，对它进行修改时使用的Log
 */
public class LogSet<E> implements Set<E>
{
    private final Field field;
    private final Set<E> wrapped;

    public LogSet(Field field, Set<E> wrapped)
    {
        this.field = field;
        this.wrapped = wrapped;
    }

    @Override
    public boolean add(E e)
    {
        if (wrapped.add(e))
        {
            change().logAdd(e);
            return true;
        }

        return false;
    }

    @Override
    public boolean addAll(Collection<? extends E> c)
    {
        boolean modified = false;

        for (E e : c)
        {
            if (add(e))
            {
                modified = true;
            }
        }

        return modified;
    }

    @Override
    public void clear()
    {
        for (E e : wrapped)
        {
            change().logRemove(e);
        }

        wrapped.clear();
    }

    @Override
    public boolean contains(Object o)
    {
        return wrapped.contains(o);
    }

    @Override
    public boolean containsAll(Collection<?> c)
    {
        return wrapped.containsAll(c);
    }

    @Override
    public int hashCode()
    {
        return wrapped.hashCode();
    }

    @Override
    public boolean equals(Object o)
    {
        if (this == o)
        {
            return true;
        }
        if (o == null || getClass() != o.getClass())
        {
            return false;
        }
        LogSet<?> logSet = (LogSet<?>)o;
        return Objects.equals(field, logSet.field) && Objects.equals(wrapped, logSet.wrapped);
    }

    @Override
    public boolean isEmpty()
    {
        return wrapped.isEmpty();
    }

    @Override
    public Iterator<E> iterator()
    {
        return new WrapIt();
    }

    @SuppressWarnings("unchecked")
    @Override
    public boolean remove(Object o)
    {
        if (wrapped.remove(o))
        {
            change().logRemove((E)o);
            return true;
        }
        return false;
    }

    @Override
    public boolean removeAll(Collection<?> c)
    {
        boolean modified = false;

        for (Object obj : c)
        {
            if (remove(obj))
            {
                modified = true;
            }
        }

        return modified;
    }

    @Override
    public boolean retainAll(Collection<?> c)
    {
        boolean modified = false;
        Iterator<E> e = iterator();
        while (e.hasNext())
        {
            if (!c.contains(e.next()))
            {
                e.remove();
                modified = true;
            }
        }
        return modified;
    }

    @Override
    public int size()
    {
        return wrapped.size();
    }

    @Override
    public Object[] toArray()
    {
        return wrapped.toArray();
    }

    @Override
    public <T> T[] toArray(T[] a)
    {
        return wrapped.toArray(a);
    }

    private class WrapIt implements Iterator<E>
    {
        Iterator<E> it = wrapped.iterator();
        E current;

        @Override
        public boolean hasNext()
        {
            return it.hasNext();
        }

        @Override
        public E next()
        {
            this.current = it.next();
            return this.current;
        }

        @Override
        public void remove()
        {
            change().logRemove(current);
            it.remove();
        }
    }

    @SuppressWarnings("unchecked")
    private SetLog getLog()
    {
        Transaction transaction = Transaction.current();
        Log log = transaction.getLog(this.field);
        if (log == null)
        {
            log = new SetLog();
            transaction.addLog(this.field, log);
        }
        return (SetLog)log;
    }

    public final class SetLog implements Log
    {
        private SetChange<E> change = new SetChange<E>();

        @Override
        public void commit()
        {
            if (change.isSetChanged())
            {
                field.notifyLog(this);
            }
        }

        @Override
        public void rollback()
        {
            wrapped.removeAll(change.getAdded());
            wrapped.addAll(change.getRemoved());
            Set<E> old = change.getOld();
            for (E e : old)
            {
                wrapped.remove(e);
                wrapped.add(e);
            }

            change.clear();
        }

        @Override
        public Change getChange()
        {
            return change;
        }

        public Set<E> getWrapped()
        {
            return wrapped;
        }
    }

    private SetChange<E> change()
    {
        return getLog().change;
    }
}
