package sothoth.ocean.transaction.log;

import sothoth.ocean.base.Bean;
import sothoth.ocean.base.Change;
import sothoth.ocean.base.Field;
import sothoth.ocean.base.Log;
import sothoth.ocean.transaction.Transaction;

import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;

/**
 * 猜想：当一个Field的数据类型是List的时候，对它进行修改时使用的Log
 */
public final class LogList<E> implements List<E>
{
    private final Field field;
    private final List<E> wrapped;

    public LogList(Field field, List<E> wrapped)
    {
        this.field = field;
        this.wrapped = wrapped;
    }

    @Override
    public boolean add(E e)
    {
        checkElement(e);
        beforeChange();
        if (wrapped.add(e))
        {
            adjustIndex(wrapped.size() - 1, 1);
            return true;
        }
        return false;
    }

    @Override
    public void add(int index, E element)
    {
        checkElement(element);
        beforeChange();
        wrapped.add(index, element);
        adjustIndexToEnd(index);
    }

    @Override
    public boolean addAll(Collection<? extends E> c)
    {
        beforeChange();
        int index = wrapped.size();
        for (E e : c)
        {
            checkElement(e);
            wrapped.add(e);
        }
        adjustIndexToEnd(index);
        return true;
    }

    @Override
    public boolean addAll(int index, Collection<? extends E> c)
    {
        beforeChange();
        int i = index;
        for (E e : c)
        {
            checkElement(e);
            wrapped.add(i, e);
            i++;
        }
        adjustIndexToEnd(index);
        return true;
    }

    @Override
    public void clear()
    {
        beforeChange();
        for (E e : wrapped)
        {
            beforeRemove(e);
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
    public boolean equals(Object obj)
    {
        return wrapped.equals(obj);
    }

    @Override
    public E get(int index)
    {
        return wrapped.get(index);
    }

    @Override
    public int hashCode()
    {
        return wrapped.hashCode();
    }

    @Override
    public int indexOf(Object o)
    {
        return wrapped.indexOf(o);
    }

    @Override
    public boolean isEmpty()
    {
        return wrapped.isEmpty();
    }

    @Deprecated
    private class WrapIt implements Iterator<E>
    {
        private Iterator<E> it = wrapped.iterator();
        private E current;

        @Override
        public boolean hasNext()
        {
            return it.hasNext();
        }

        @Override
        public E next()
        {
            current = it.next();
            return current;
        }

        @Override
        public void remove()
        {
            beforeChange();
            beforeRemove(current);
            it.remove();
        }
    }

    @Override
    public Iterator<E> iterator()
    {
        return new WrapListIt();
    }

    @Override
    public int lastIndexOf(Object o)
    {
        return wrapped.lastIndexOf(o);
    }

    private class WrapListIt implements ListIterator<E>
    {
        private ListIterator<E> it;
        private E current;

        WrapListIt()
        {
            it = wrapped.listIterator();
        }

        WrapListIt(int index)
        {
            it = wrapped.listIterator(index);
        }

        @Override
        public void add(E e)
        {
            checkElement(e);
            beforeChange();
            it.add(e);
            adjustIndexToEnd(it.nextIndex());
        }

        @Override
        public boolean hasNext()
        {
            return it.hasNext();
        }

        @Override
        public boolean hasPrevious()
        {
            return it.hasPrevious();
        }

        @Override
        public E next()
        {
            current = it.next();
            return current;
        }

        @Override
        public int nextIndex()
        {
            return it.nextIndex();
        }

        @Override
        public E previous()
        {
            current = it.previous();
            return current;
        }

        @Override
        public int previousIndex()
        {
            return it.previousIndex();
        }

        @Override
        public void remove()
        {
            beforeChange();
            beforeRemove(current);
            it.remove();
            adjustIndexToEnd(it.nextIndex());
        }

        @Override
        public void set(E e)
        {
            checkElement(e);
            beforeChange();
            beforeRemove(current);
            it.set(e);
            adjustIndex(it.nextIndex() - 1, 1);
        }
    }

    @Override
    public ListIterator<E> listIterator()
    {
        return new WrapListIt();
    }

    @Override
    public ListIterator<E> listIterator(int index)
    {
        return new WrapListIt(index);
    }

    @Override
    public E remove(int index)
    {
        beforeChange();
        E removed = wrapped.remove(index);
        beforeRemove(removed);
        adjustIndexToEnd(index);
        return removed;
    }

    @Override
    public boolean remove(Object o)
    {
        int index = this.indexOf(o);
        if (index < 0)
        {
            return false;
        }
        remove(index);
        return true;
    }

    @Override
    public boolean removeAll(Collection<?> c)
    {
        boolean modified = false;
        Iterator<?> e = iterator();
        while (e.hasNext())
        {
            if (c.contains(e.next()))
            {
                e.remove();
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
    public E set(int index, E element)
    {
        beforeChange();
        E removed = wrapped.set(index, element);
        beforeRemove(removed);
        adjustIndex(index, 1);
        return removed;
    }

    @Override
    public int size()
    {
        return wrapped.size();
    }

    @Override
    public List<E> subList(int fromIndex, int toIndex)
    {
        return new LogList<E>(field, wrapped.subList(fromIndex, toIndex));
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

    @Override
    public String toString()
    {
        return wrapped.toString();
    }

    private void beforeChange()
    {
        ListLog log = getLog();
        log.saveOld();
    }

    private void beforeRemove(E e)
    {
        Transaction.setField(e, null);
    }

    private void adjustIndexToEnd(int index)
    { //需要更新下标
        adjustIndex(index, wrapped.size() - index);
    }

    private void checkElement(E e)
    {
        if (isElementHasField(e))
        {
            throw new RuntimeException("element already has field");
        }
    }

    private void adjustIndex(int index, int num)
    { //remove 造成index及其后续元素以为，需要更新下标
        for (int i = index; i < index + num; i++)
        {
            Field detailField = new Field(field.getParent(), field.getFieldName(), i);
            Transaction.setFieldUnsafe(wrapped.get(i), detailField);
        }
    }

    private boolean isElementHasField(E element)
    {
        if (element instanceof Bean)
        {
            Bean bean = (Bean)element;
            return bean.hasField();
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private ListLog getLog()
    {
        Transaction transaction = Transaction.current();
        Log log = transaction.getLog(this.field);
        if (log == null)
        {
            log = new ListLog();
            transaction.addLog(this.field, log);
        }
        return (ListLog)log;
    }

    public final class ListLog implements Log
    {
        private Object[] old;

        @Override
        public void commit()
        {
            if (old != null)
            {
                field.notifyLog(this);
            }
        }

        @Override
        public Change getChange()
        {
            return null;
        }

        @Override
        @SuppressWarnings("unchecked")
        public void rollback()
        {
            if (old == null)
            {
                return;
            }

            wrapped.clear();
            for (int i = 0; i < old.length; i++)
            {
                wrapped.add((E)old[i]);
            }
        }

        public void saveOld()
        {
            if (this.old == null)
            {
                this.old = wrapped.toArray();
            }
        }

        public List<E> getWrapped()
        {
            return wrapped;
        }
    }
}
