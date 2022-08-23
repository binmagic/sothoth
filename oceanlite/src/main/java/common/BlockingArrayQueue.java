package common;

//
//========================================================================
//Copyright (c) 1995-2016 Mort Bay Consulting Pty. Ltd.
//------------------------------------------------------------------------
//All rights reserved. This program and the accompanying materials
//are made available under the terms of the Eclipse Public License v1.0
//and Apache License v2.0 which accompanies this distribution.
//
//  The Eclipse Public License is available at
//  http://www.eclipse.org/legal/epl-v10.html
//
//  The Apache License v2.0 is available at
//  http://www.opensource.org/licenses/apache2.0.php
//
//You may elect to redistribute this code under either of these licenses.
//========================================================================
//

import java.util.AbstractList;
import java.util.Collection;
import java.util.Iterator;
import java.util.ListIterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * A BlockingQueue backed by a circular array capable or growing.
 * <p/>
 * This queue is uses a variant of the two lock queue algorithm to provide an efficient queue or list backed by a growable circular array.
 * <p/>
 * Unlike {@link java.util.concurrent.ArrayBlockingQueue}, this class is able to grow and provides a blocking put call.
 * <p/>
 * The queue has both a capacity (the size of the array currently allocated) and a max capacity (the maximum size that may be allocated), which defaults to
 * {@link Integer#MAX_VALUE}.
 *
 * @param <E> The element type
 */
public class BlockingArrayQueue<E> extends AbstractList<E> implements BlockingQueue<E>
{
    /**
     * The head offset in the {@link #indexes} array, displaced by 15 slots to avoid false sharing with the array length (stored before the first element of the
     * array itself).
     */
    private static final int HEAD_OFFSET = MemoryUtils.getIntegersPerCacheLine() - 1;
    /**
     * The tail offset in the {@link #indexes} array, displaced by 16 slots from the head to avoid false sharing with it.
     */
    private static final int TAIL_OFFSET = HEAD_OFFSET + MemoryUtils.getIntegersPerCacheLine();
    /**
     * Default initial capacity, 128.
     */
    public static final int DEFAULT_CAPACITY = 128;
    /**
     * Default growth factor, 64.
     */
    public static final int DEFAULT_GROWTH = 64;

    private final int maxCapacity;
    private final int growCapacity;
    /**
     * Array that holds the head and tail indexes, separated by a cache line to avoid false sharing
     */
    private final int[] indexes = new int[TAIL_OFFSET + 1];
    private final Lock tailLock = new ReentrantLock();
    private final AtomicInteger size = new AtomicInteger();
    private final Lock headLock = new ReentrantLock();
    private final Condition notEmpty = headLock.newCondition();
    private Object[] elements;

    /**
     * Creates an unbounded {@link BlockingArrayQueue} with default initial capacity and grow factor.
     *
     * @see #DEFAULT_CAPACITY
     * @see #DEFAULT_GROWTH
     */
    public BlockingArrayQueue()
    {
        elements = new Object[DEFAULT_CAPACITY];
        growCapacity = DEFAULT_GROWTH;
        maxCapacity = Integer.MAX_VALUE;
    }

    /**
     * Creates a bounded {@link BlockingArrayQueue} that does not grow. The capacity of the queue is fixed and equal to the given parameter.
     *
     * @param maxCapacity the maximum capacity
     */
    public BlockingArrayQueue(int maxCapacity)
    {
        elements = new Object[maxCapacity];
        growCapacity = -1;
        this.maxCapacity = maxCapacity;
    }

    /**
     * Creates an unbounded {@link BlockingArrayQueue} that grows by the given parameter.
     *
     * @param capacity the initial capacity
     * @param growBy the growth factor
     */
    public BlockingArrayQueue(int capacity, int growBy)
    {
        elements = new Object[capacity];
        growCapacity = growBy;
        maxCapacity = Integer.MAX_VALUE;
    }

    /**
     * Create a bounded {@link BlockingArrayQueue} that grows by the given parameter.
     *
     * @param capacity the initial capacity
     * @param growBy the growth factor
     * @param maxCapacity the maximum capacity
     */
    public BlockingArrayQueue(int capacity, int growBy, int maxCapacity)
    {
        if (capacity > maxCapacity)
        {
            throw new IllegalArgumentException();
        }
        elements = new Object[capacity];
        growCapacity = growBy;
        this.maxCapacity = maxCapacity;
    }

    /*----------------------------------------------------------------------------*/
    /* Collection methods */
    /*----------------------------------------------------------------------------*/

    @Override
    public void clear()
    {

        tailLock.lock();
        try
        {

            headLock.lock();
            try
            {
                indexes[HEAD_OFFSET] = 0;
                indexes[TAIL_OFFSET] = 0;
                size.set(0);
            }
            finally
            {
                headLock.unlock();
            }
        }
        finally
        {
            tailLock.unlock();
        }
    }

    @Override
    public int size()
    {
        return size.get();
    }

    @Override
    public Iterator<E> iterator()
    {
        return listIterator();
    }

    /*----------------------------------------------------------------------------*/
    /* Queue methods */
    /*----------------------------------------------------------------------------*/

    @SuppressWarnings("unchecked")
    @Override
    public E poll()
    {
        if (size.get() == 0)
        {
            return null;
        }

        E e = null;

        headLock.lock(); // Size cannot shrink
        try
        {
            if (size.get() > 0)
            {
                final int head = indexes[HEAD_OFFSET];
                e = (E)elements[head];
                elements[head] = null;
                indexes[HEAD_OFFSET] = (head + 1) % elements.length;
                if (size.decrementAndGet() > 0)
                {
                    notEmpty.signal();
                }
            }
        }
        finally
        {
            headLock.unlock();
        }
        return e;
    }

    @SuppressWarnings("unchecked")
    @Override
    public E peek()
    {
        if (size.get() == 0)
        {
            return null;
        }

        E e = null;

        headLock.lock(); // Size cannot shrink
        try
        {
            if (size.get() > 0)
            {
                e = (E)elements[indexes[HEAD_OFFSET]];
            }
        }
        finally
        {
            headLock.unlock();
        }
        return e;
    }

    @Override
    public E remove()
    {
        E e = poll();
        if (e == null)
        {
            throw new NoSuchElementException();
        }
        return e;
    }

    @Override
    public E element()
    {
        E e = peek();
        if (e == null)
        {
            throw new NoSuchElementException();
        }
        return e;
    }

    /*----------------------------------------------------------------------------*/
    /* BlockingQueue methods */
    /*----------------------------------------------------------------------------*/

    @SuppressWarnings("checkstyle:HiddenField")
    @Override
    public boolean offer(E e)
    {
        Objects.requireNonNull(e);

        boolean notEmpty = false;
        tailLock.lock(); // Size cannot grow... only shrink
        try
        {
            int size = this.size.get();
            if (size >= maxCapacity)
            {
                return false;
            }

            // Should we expand array?
            if (size == elements.length)
            {
                headLock.lock();
                try
                {
                    if (!grow())
                    {
                        return false;
                    }
                }
                finally
                {
                    headLock.unlock();
                }
            }

            // Re-read head and tail after a possible grow
            int tail = indexes[TAIL_OFFSET];
            elements[tail] = e;
            indexes[TAIL_OFFSET] = (tail + 1) % elements.length;
            notEmpty = this.size.getAndIncrement() == 0;
        }
        finally
        {
            tailLock.unlock();
        }

        if (notEmpty)
        {
            headLock.lock();
            try
            {
                this.notEmpty.signal();
            }
            finally
            {
                headLock.unlock();
            }
        }

        return true;
    }

    @Override
    public boolean add(E e)
    {
        if (offer(e))
        {
            return true;
        }
        else
        {
            throw new IllegalStateException();
        }
    }

    @Override
    public void put(E o) throws InterruptedException
    {
        // The mechanism to await and signal when the queue is full is not implemented
        throw new UnsupportedOperationException();
    }

    @SuppressWarnings("checkstyle:OverloadMethodsDeclarationOrder")
    @Override
    public boolean offer(E o, long timeout, TimeUnit unit) throws InterruptedException
    {
        // The mechanism to await and signal when the queue is full is not implemented
        throw new UnsupportedOperationException();
    }

    @SuppressWarnings("unchecked")
    @Override
    public E take() throws InterruptedException
    {
        E e = null;

        headLock.lockInterruptibly(); // Size cannot shrink
        try
        {
            try
            {
                while (size.get() == 0)
                {
                    notEmpty.await();
                }
            }
            catch (InterruptedException ex)
            {
                notEmpty.signal();
                throw ex;
            }

            final int head = indexes[HEAD_OFFSET];
            e = (E)elements[head];
            elements[head] = null;
            indexes[HEAD_OFFSET] = (head + 1) % elements.length;

            if (size.decrementAndGet() > 0)
            {
                notEmpty.signal();
            }
        }
        finally
        {
            headLock.unlock();
        }
        return e;
    }

    @SuppressWarnings({"unchecked", "checkstyle:OverloadMethodsDeclarationOrder"})
    @Override
    public E poll(long time, TimeUnit unit) throws InterruptedException
    {
        long nanos = unit.toNanos(time);
        E element = null;

        headLock.lockInterruptibly(); // Size cannot shrink
        try
        {
            try
            {
                while (size.get() == 0)
                {
                    if (nanos <= 0)
                    {
                        return null;
                    }
                    nanos = notEmpty.awaitNanos(nanos);
                }
            }
            catch (InterruptedException e)
            {
                notEmpty.signal();
                throw e;
            }

            int head = indexes[HEAD_OFFSET];
            element = (E)elements[head];
            elements[head] = null;
            indexes[HEAD_OFFSET] = (head + 1) % elements.length;

            if (size.decrementAndGet() > 0)
            {
                notEmpty.signal();
            }
        }
        finally
        {
            headLock.unlock();
        }
        return element;
    }

    @SuppressWarnings("checkstyle:OverloadMethodsDeclarationOrder")
    @Override
    public boolean remove(Object o)
    {

        tailLock.lock();
        try
        {

            headLock.lock();
            try
            {
                if (isEmpty())
                {
                    return false;
                }

                final int head = indexes[HEAD_OFFSET];
                final int tail = indexes[TAIL_OFFSET];
                final int capacity = elements.length;

                int i = head;
                while (true)
                {
                    if (Objects.equals(elements[i], o))
                    {
                        remove(i >= head ? i - head : capacity - head + i);
                        return true;
                    }
                    ++i;
                    if (i == capacity)
                    {
                        i = 0;
                    }
                    if (i == tail)
                    {
                        return false;
                    }
                }
            }
            finally
            {
                headLock.unlock();
            }
        }
        finally
        {
            tailLock.unlock();
        }
    }

    @Override
    public int remainingCapacity()
    {

        tailLock.lock();
        try
        {

            headLock.lock();
            try
            {
                return getCapacity() - size();
            }
            finally
            {
                headLock.unlock();
            }
        }
        finally
        {
            tailLock.unlock();
        }
    }

    @Override
    public int drainTo(Collection<? super E> c)
    {
        throw new UnsupportedOperationException();
    }

    @Override
    public int drainTo(Collection<? super E> c, int maxElements)
    {
        throw new UnsupportedOperationException();
    }

    /*----------------------------------------------------------------------------*/
    /* List methods */
    /*----------------------------------------------------------------------------*/

    @SuppressWarnings("unchecked")
    @Override
    public E get(int index)
    {

        tailLock.lock();
        try
        {

            headLock.lock();
            try
            {
                if (index < 0 || index >= size.get())
                {
                    throw new IndexOutOfBoundsException("!(" + 0 + "<" + index + "<=" + size + ")");
                }
                int i = indexes[HEAD_OFFSET] + index;
                int capacity = elements.length;
                if (i >= capacity)
                {
                    i -= capacity;
                }
                return (E)elements[i];
            }
            finally
            {
                headLock.unlock();
            }
        }
        finally
        {
            tailLock.unlock();
        }
    }

    @SuppressWarnings({"checkstyle:HiddenField", "checkstyle:OverloadMethodsDeclarationOrder", "checkstyle:InnerAssignment"})
    @Override
    public void add(int index, E e)
    {
        if (e == null)
        {
            throw new NullPointerException();
        }

        tailLock.lock();
        try
        {

            headLock.lock();
            try
            {
                final int size = this.size.get();

                if (index < 0 || index > size)
                {
                    throw new IndexOutOfBoundsException("!(" + 0 + "<" + index + "<=" + this.size + ")");
                }

                if (index == size)
                {
                    add(e);
                }
                else
                {
                    if (indexes[TAIL_OFFSET] == indexes[HEAD_OFFSET])
                    {
                        if (!grow())
                        {
                            throw new IllegalStateException("full");
                        }
                    }

                    // Re-read head and tail after a possible grow
                    int i = indexes[HEAD_OFFSET] + index;
                    int capacity = elements.length;

                    if (i >= capacity)
                    {
                        i -= capacity;
                    }

                    this.size.incrementAndGet();
                    int tail = indexes[TAIL_OFFSET];
                    indexes[TAIL_OFFSET] = tail = (tail + 1) % capacity;

                    if (i < tail)
                    {
                        System.arraycopy(elements, i, elements, i + 1, tail - i);
                        elements[i] = e;
                    }
                    else
                    {
                        if (tail > 0)
                        {
                            System.arraycopy(elements, 0, elements, 1, tail);
                            elements[0] = elements[capacity - 1];
                        }

                        System.arraycopy(elements, i, elements, i + 1, capacity - i - 1);
                        elements[i] = e;
                    }
                }
            }
            finally
            {
                headLock.unlock();
            }
        }
        finally
        {
            tailLock.unlock();
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public E set(int index, E e)
    {
        Objects.requireNonNull(e);

        tailLock.lock();
        try
        {

            headLock.lock();
            try
            {
                if (index < 0 || index >= size.get())
                {
                    throw new IndexOutOfBoundsException("!(" + 0 + "<" + index + "<=" + size + ")");
                }

                int i = indexes[HEAD_OFFSET] + index;
                int capacity = elements.length;
                if (i >= capacity)
                {
                    i -= capacity;
                }
                E old = (E)elements[i];
                elements[i] = e;
                return old;
            }
            finally
            {
                headLock.unlock();
            }
        }
        finally
        {
            tailLock.unlock();
        }
    }

    @SuppressWarnings({"unchecked", "checkstyle:OverloadMethodsDeclarationOrder"})
    @Override
    public E remove(int index)
    {

        tailLock.lock();
        try
        {

            headLock.lock();
            try
            {
                if (index < 0 || index >= size.get())
                {
                    throw new IndexOutOfBoundsException("!(" + 0 + "<" + index + "<=" + size + ")");
                }

                int i = indexes[HEAD_OFFSET] + index;
                int capacity = elements.length;
                if (i >= capacity)
                {
                    i -= capacity;
                }
                E old = (E)elements[i];

                int tail = indexes[TAIL_OFFSET];
                if (i < tail)
                {
                    System.arraycopy(elements, i + 1, elements, i, tail - i);
                    --indexes[TAIL_OFFSET];
                }
                else
                {
                    System.arraycopy(elements, i + 1, elements, i, capacity - i - 1);
                    elements[capacity - 1] = elements[0];
                    if (tail > 0)
                    {
                        System.arraycopy(elements, 1, elements, 0, tail);
                        --indexes[TAIL_OFFSET];
                    }
                    else
                    {
                        indexes[TAIL_OFFSET] = capacity - 1;
                    }
                    elements[indexes[TAIL_OFFSET]] = null;
                }

                size.decrementAndGet();

                return old;
            }
            finally
            {
                headLock.unlock();
            }
        }
        finally
        {
            tailLock.unlock();
        }
    }

    @SuppressWarnings("checkstyle:HiddenField")
    @Override
    public ListIterator<E> listIterator(int index)
    {

        tailLock.lock();
        try
        {

            headLock.lock();
            try
            {
                Object[] elements = new Object[size()];
                if (size() > 0)
                {
                    int head = indexes[HEAD_OFFSET];
                    int tail = indexes[TAIL_OFFSET];
                    if (head < tail)
                    {
                        System.arraycopy(this.elements, head, elements, 0, tail - head);
                    }
                    else
                    {
                        int chunk = this.elements.length - head;
                        System.arraycopy(this.elements, head, elements, 0, chunk);
                        System.arraycopy(this.elements, 0, elements, chunk, tail);
                    }
                }
                return new Itr(elements, index);
            }
            finally
            {
                headLock.unlock();
            }
        }
        finally
        {
            tailLock.unlock();
        }
    }

    /*----------------------------------------------------------------------------*/
    /* Additional methods */
    /*----------------------------------------------------------------------------*/

    /**
     * get the current capacity of this queue
     *
     * @return the current capacity of this queue
     */
    public int getCapacity()
    {
        tailLock.lock();
        try
        {
            return elements.length;
        }
        finally
        {
            tailLock.unlock();
        }
    }

    /**
     * get the max capacity of this queue
     *
     * @return the max capacity of this queue, or -1 if this queue is unbounded
     */
    public int getMaxCapacity()
    {
        return maxCapacity;
    }

    /*----------------------------------------------------------------------------*/
    /* Implementation methods */
    /*----------------------------------------------------------------------------*/

    @SuppressWarnings("checkstyle:HiddenField")
    private boolean grow()
    {
        if (growCapacity <= 0)
        {
            return false;
        }

        tailLock.lock();
        try
        {

            headLock.lock();
            try
            {
                final int head = indexes[HEAD_OFFSET];
                final int tail = indexes[TAIL_OFFSET];
                final int newTail;
                final int capacity = elements.length;

                Object[] elements = new Object[capacity + growCapacity];

                if (head < tail)
                {
                    newTail = tail - head;
                    System.arraycopy(this.elements, head, elements, 0, newTail);
                }
                else if (head > tail || size.get() > 0)
                {
                    newTail = capacity + tail - head;
                    int cut = capacity - head;
                    System.arraycopy(this.elements, head, elements, 0, cut);
                    System.arraycopy(this.elements, 0, elements, cut, tail);
                }
                else
                {
                    newTail = 0;
                }

                this.elements = elements;
                indexes[HEAD_OFFSET] = 0;
                indexes[TAIL_OFFSET] = newTail;
                return true;
            }
            finally
            {
                headLock.unlock();
            }
        }
        finally
        {
            tailLock.unlock();
        }
    }

    private class Itr implements ListIterator<E>
    {
        @SuppressWarnings("checkstyle:MemberName")
        private final Object[] _elements;
        @SuppressWarnings("checkstyle:MemberName")
        private int _cursor;

        Itr(Object[] elements, int offset)
        {
            _elements = elements;
            _cursor = offset;
        }

        @Override
        public boolean hasNext()
        {
            return _cursor < _elements.length;
        }

        @SuppressWarnings("unchecked")
        @Override
        public E next()
        {
            return (E)_elements[_cursor++];
        }

        @Override
        public boolean hasPrevious()
        {
            return _cursor > 0;
        }

        @SuppressWarnings("unchecked")
        @Override
        public E previous()
        {
            return (E)_elements[--_cursor];
        }

        @Override
        public int nextIndex()
        {
            return _cursor + 1;
        }

        @Override
        public int previousIndex()
        {
            return _cursor - 1;
        }

        @Override
        public void remove()
        {
            throw new UnsupportedOperationException();
        }

        @Override
        public void set(E e)
        {
            throw new UnsupportedOperationException();
        }

        @Override
        public void add(E e)
        {
            throw new UnsupportedOperationException();
        }
    }

    private static final class MemoryUtils
    {
        @SuppressWarnings("checkstyle:ConstantName")
        private static final int cacheLineBytes = 64;

        private MemoryUtils()
        {
        }

        public static int getCacheLineBytes()
        {
            return cacheLineBytes;
        }

        public static int getIntegersPerCacheLine()
        {
            return getCacheLineBytes() >> 2;
        }
    }
}
