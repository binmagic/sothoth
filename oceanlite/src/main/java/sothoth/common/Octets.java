package sothoth.common;

import java.nio.ByteBuffer;

/**
 * 字节容器，管理一段字节数据
 */
public final class Octets
{
    private int capacity;
    private byte[] buffer = null;
    private int start = 0;
    private int size = 0;

    private ByteBuffer bb = null;

    public Octets()
    {
        this(Integer.MAX_VALUE);
    }

    public Octets(Octets oc)
    {
        this.buffer = oc.buffer;
        this.capacity = oc.capacity;
        this.start = oc.start;
        this.size = oc.size;
    }

    public Octets(int capacity)
    {
        if (capacity < 16)
        {
            capacity = 16;
        }

        this.capacity = capacity;
        this.buffer = new byte[16];
    }

    public Octets(int capacity, int initialSize)
    {
        if (capacity < 16)
        {
            capacity = 16;
        }

        if (initialSize < 16)
        {
            initialSize = 16;
        }

        if (initialSize > capacity)
        {
            initialSize = capacity;
        }

        this.capacity = capacity;
        this.buffer = new byte[initialSize];
    }

    public Octets(byte[] buffer, int capacity)
    {
        if (capacity < buffer.length)
        {
            throw new RuntimeException("wrong arg");
        }
        this.capacity = capacity;
        this.buffer = buffer;
        this.size = buffer.length;
    }

    public int size()
    {
        return this.size;
    }

    public int start()
    {
        return this.start;
    }

    public int capacity()
    {
        return this.capacity;
    }

    public boolean isEmpty()
    {
        return this.size == 0;
    }

    public boolean isFull()
    {
        return this.size == this.capacity;
    }

    public void clear()
    {
        this.start = 0;
        this.size = 0;
    }

    public Octets roundup()
    {
        if (this.buffer.length < this.capacity)
        {
            int newLength = this.buffer.length;
            newLength <<= 1;
            if (newLength > this.capacity)
            {
                newLength = this.capacity;
            }

            byte[] newBuffer = new byte[newLength];
            this.copyTo(newBuffer, 0);
            this.start = 0;
            this.buffer = newBuffer;
            if (this.bb != null)
            {
                this.bb = ByteBuffer.wrap(this.buffer, 0, this.buffer.length);
            }
            return this;
        }

        throw new OctetsOverflowException();
    }

    public void copyTo(byte[] dstBuffer, int destPos)
    {
        int rightSize = this.buffer.length - this.start;
        if (rightSize < this.size)
        {
            System.arraycopy(this.buffer, this.start, dstBuffer, destPos, rightSize);
            System.arraycopy(this.buffer, 0, dstBuffer, destPos + rightSize, this.size - rightSize);
        }
        else
        {
            System.arraycopy(this.buffer, this.start, dstBuffer, destPos, this.size);
        }
    }

    public void copyFrom(Octets x, int size)
    {
        if (size < 0 || size > x.size())
        {
            throw new RuntimeException("wrong arg");
        }

        if (size == 0)
        {
            return;
        }

        x.arrange(false);
        this.push(x.buffer, x.start, size);
    }

    public void reserve(int size)
    {
        if (size <= this.buffer.length)
        {
            return;
        }

        if (size > this.capacity)
        {
            throw new OctetsOverflowException(String.format("buffer size=%d overflow capacity=%d", size, capacity));
        }

        int length = 16;
        while (length < size)
        {
            length <<= 1;
        }

        if (length > this.capacity)
        {
            length = this.capacity;
        }

        byte[] newBuffer = new byte[length];
        this.copyTo(newBuffer, 0);
        this.buffer = newBuffer;
        this.start = 0;
        if (this.bb != null)
        {
            this.bb = ByteBuffer.wrap(this.buffer, 0, this.buffer.length);
        }
    }

    public byte[] getBytes()
    {
        return this.buffer;
    }

    public ByteBuffer getWriteBytebuffer()
    {
        reserve(size + 1);

        if (bb == null)
        {
            bb = ByteBuffer.wrap(this.buffer, 0, this.buffer.length);
        }

        bb.clear();

        int next = this.start + this.size;
        if (next < this.buffer.length)
        {
            bb.position(next);
            bb.limit(this.buffer.length);
        }
        else
        {
            bb.position(next - this.buffer.length);
            bb.limit(this.start);
        }

        return bb;
    }

    public ByteBuffer getReadBytebuffer()
    {
        if (bb == null)
        {
            bb = ByteBuffer.wrap(this.buffer, 0, this.buffer.length);
        }

        bb.clear();
        bb.position(this.start);
        int next = this.start + this.size;
        if (next <= this.buffer.length)
        {
            bb.limit(next);
        }
        else
        {
            bb.limit(this.buffer.length);
        }

        return bb;
    }

    public Octets pushRollback(int count)
    {
        if (count < 0 || count > size)
        {
            throw new RuntimeException("wrong argument");
        }

        this.size -= count;
        return this;
    }

    public Octets pushCount(int count)
    {
        if (count < 0)
        {
            throw new RuntimeException("wrong argument");
        }

        this.size += count;
        this.reserve(this.size);
        return this;
    }

    public Octets popCount(int count)
    {
        if (count < 0)
        {
            throw new RuntimeException("wrong argument " + count);
        }

        if (count > this.size)
        {
            throw new RuntimeException(String.format("buffer empty:pop_count=%d,size=%d", count, this.size));
        }

        this.start += count;
        if (this.start >= this.buffer.length)
        {
            this.start -= this.buffer.length;
        }
        this.size -= count;
        return this;
    }

    public Octets popRollback(int count)
    {
        if (count < 0)
        {
            throw new RuntimeException("wrong argument");
        }

        if (count == 0)
        {
            return this;
        }

        this.size += count;
        this.reserve(this.size);
        this.start -= count;
        if (this.start < 0)
        {
            this.start += this.buffer.length;
        }
        return this;
    }

    public Octets push(boolean x)
    {
        return this.push((byte)(x ? 1 : 0));
    }

    public Octets push(byte x)
    {
        reserve(this.size + 1);
        return pushByte(x);
    }

    public Octets push(short x)
    {
        reserve(this.size + 2);
        return this.pushByte((byte)x).pushByte((byte)(x >> 8));
    }

    public Octets push(int x)
    {
        reserve(this.size + 4);
        return this.pushByte((byte)x).pushByte((byte)(x >> 8)).pushByte((byte)(x >> 16)).pushByte((byte)(x >> 24));
    }

    public Octets push(long x)
    {
        reserve(this.size + 8);
        return this.pushByte((byte)x).pushByte((byte)(x >> 8)).pushByte((byte)(x >> 16)).pushByte((byte)(x >> 24)).pushByte((byte)(x >> 32))
                       .pushByte((byte)(x >> 40)).pushByte((byte)(x >> 48)).pushByte((byte)(x >> 56));
    }

    public Octets push(float x)
    {
        return this.push(Float.floatToRawIntBits(x));
    }

    public Octets push(double x)
    {
        return this.push(Double.doubleToRawLongBits(x));
    }

    @SuppressWarnings("checkstyle:HiddenField")
    public Octets push(String x)
    {
        try
        {
            byte[] buffer = x.getBytes("UTF-8");
            this.push(buffer.length);
            if (buffer.length > 0)
            {
                return this.push(buffer);
            }
        }
        catch (java.io.UnsupportedEncodingException e)
        {
            throw new RuntimeException("wrong charset name");
        }

        return this;
    }

    public Octets push(Octets x)
    {
        x.arrange(false);
        this.push(x.size);
        if (x.size > 0)
        {
            return this.push(x.buffer, x.start, x.size);
        }
        return this;
    }

    private Octets push(byte[] src)
    {
        return this.push(src, 0, src.length);
    }

    public Octets push(byte[] src, int offset, int length)
    {
        this.reserve(this.size + length);

        int next = this.start + this.size;
        if (next >= this.buffer.length)
        {
            next -= this.buffer.length;
        }

        int right = this.buffer.length - next;
        if (right < length)
        {
            System.arraycopy(src, offset, this.buffer, next, right);
            System.arraycopy(src, offset + right, this.buffer, 0, length - right);
        }
        else
        {
            System.arraycopy(src, offset, this.buffer, next, length);
        }

        return this.pushCount(length);
    }

    public Octets push(Marshal x)
    {
        return x.marshal(this);
    }

    public boolean popBoolean()
    {
        return this.popByte() == 1;
    }

    public byte popByte()
    {
        if (this.size <= 0)
        {
            throw new OctetsUnderflowException();
        }

        final byte r = this.buffer[this.start];

        --this.size;
        ++this.start;
        if (this.start >= this.buffer.length)
        {
            this.start = 0;
        }
        return r;
    }

    public short popShort()
    {
        byte b0 = popByte();
        byte b1 = popByte();
        return (short)((b0 & 0xff) | (b1 << 8));
    }

    public int popInt()
    {
        byte b0 = popByte();
        byte b1 = popByte();
        byte b2 = popByte();
        byte b3 = popByte();
        return (b0 & 0xff) | ((b1 & 0xff) << 8) | ((b2 & 0xff) << 16) | (b3 << 24);
    }

    @SuppressWarnings("checkstyle:BooleanExpressionComplexity")
    public long popLong()
    {
        byte b0 = popByte();
        byte b1 = popByte();
        byte b2 = popByte();
        byte b3 = popByte();
        byte b4 = popByte();
        byte b5 = popByte();
        byte b6 = popByte();
        byte b7 = popByte();

        return (((long)b0) & 0xff) | ((((long)b1) & 0xff) << 8) | ((((long)b2) & 0xff) << 16) | ((((long)b3) & 0xff) << 24) | ((((long)b4) & 0xff) << 32) | (
                (((long)b5) & 0xff) << 40) | ((((long)b6) & 0xff) << 48) | (((long)b7) << 56);
    }

    public float popFloat()
    {
        return Float.intBitsToFloat(this.popInt());
    }

    public double popDouble()
    {
        return Double.longBitsToDouble(this.popLong());
    }

    @SuppressWarnings("checkstyle:HiddenField")
    public String popString()
    {
        int length = this.popInt();
        if (length == 0)
        {
            return "";
        }

        if (length > 8192)
        {
            throw new RuntimeException("wrong string length : " + length);
        }

        byte[] buffer = new byte[length];
        this.pop(buffer);
        try
        {
            return new String(buffer, "UTF-8");
        }
        catch (java.io.UnsupportedEncodingException e)
        {
            throw new RuntimeException("wrong charset name");
        }
    }

    @SuppressWarnings("checkstyle:HiddenField")
    public Octets popOctets()
    {
        int length = this.popInt();
        if (length == 0)
        {
            return new Octets();
        }

        if (length > 1024 * 1024)
        {
            throw new RuntimeException("wrong octets length : " + length);
        }

        byte[] buffer = new byte[length];
        this.pop(buffer);
        return new Octets(buffer, Integer.MAX_VALUE);
    }

    public Octets pop(Marshal x)
    {
        return x.unmarshal(this);
    }

    private Octets pop(byte[] dst, int offset, int length)
    {
        if (length > this.size)
        {
            throw new OctetsUnderflowException();
        }

        int right = this.buffer.length - this.start;
        if (length > right)
        {
            System.arraycopy(this.buffer, this.start, dst, offset, right);
            System.arraycopy(this.buffer, 0, dst, offset + right, length - right);
        }
        else
        {
            System.arraycopy(this.buffer, this.start, dst, offset, length);
        }

        return this.popCount(length);
    }

    private Octets pop(byte[] dst)
    {
        return this.pop(dst, 0, dst.length);
    }

    public Octets arrange(boolean strict)
    {
        if (this.start == 0)
        {
            return this;
        }

        int next = this.start + this.size;
        if (!strict && next <= this.buffer.length)
        {
            return this;
        }

        byte[] tmpBuffer = new byte[this.size < 16 ? 16 : this.size];
        this.copyTo(tmpBuffer, 0);
        this.buffer = tmpBuffer;
        this.start = 0;
        if (this.bb != null)
        {
            this.bb = ByteBuffer.wrap(this.buffer, 0, this.buffer.length);
        }
        return this;
    }

    public Octets set(byte[] buffer, int offset, int length)
    {
        this.buffer = buffer;
        if (this.capacity < this.buffer.length)
        {
            this.capacity = this.buffer.length;
        }
        this.start = offset;
        this.size = length;
        return this;
    }

    public Octets copy()
    {
        Octets copy = new Octets(this);
        copy.buffer = new byte[buffer.length];
        System.arraycopy(buffer, 0, copy.buffer, 0, buffer.length);
        return copy;
    }

    private Octets pushByte(byte b)
    {
        int next = this.start + this.size;
        if (next >= this.buffer.length)
        {
            next -= this.buffer.length;
        }
        this.buffer[next] = b;
        ++this.size;
        return this;
    }

    @Override
    public int hashCode()
    {
        return (int)hash();
    }

    public long hash()
    {
        arrange(true);

        long hash = MurmurHash.hash64(this.buffer, this.size);
        if (hash < 0)
        {
            hash = -hash;
        }

        return hash;
    }

    @Override
    public boolean equals(Object obj)
    {
        if (this == obj)
        {
            return true;
        }

        if (obj == null)
        {
            return false;
        }

        if (getClass() != obj.getClass())
        {
            return false;
        }

        Octets other = (Octets)obj;
        if (this.size != other.size)
        {
            return false;
        }

        int index = 0;
        int otherIndex = 0;
        for (int i = 0; i < size; ++i)
        {
            index = start + i;
            otherIndex = other.start + i;

            if (index >= this.buffer.length)
            {
                index = 0;
            }

            if (otherIndex >= other.buffer.length)
            {
                otherIndex = 0;
            }

            if (this.buffer[index] != other.buffer[otherIndex])
            {
                return false;
            }
        }

        return true;
    }

}
