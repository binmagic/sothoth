package sothoth.ocean.util;

import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;

public final class BufferedFileChannelReader
{
    private ByteBuffer buf;
    private FileChannel channel;

    private BufferedFileChannelReader(FileChannel channel)
    {
        this.buf = ByteBuffer.allocate(8192);
        this.buf.flip();
        this.channel = channel;
    }

    public static BufferedFileChannelReader wrap(FileChannel channel)
    {
        return new BufferedFileChannelReader(channel);
    }

    public int read() throws IOException
    {
        if (!buf.hasRemaining())
        {
            buf.clear();
            int ret = channel.read(buf);
            buf.flip();

            if (ret < 0)
            {
                return -1;
            }
        }

        byte b = buf.get();
        return b >= 0 ? b : 256 + b;
    }

    public int read(byte[] b) throws IOException
    {
        return read(b, 0, b.length);
    }

    public int read(byte[] b, int off, int len) throws IOException
    {
        int remain = len;
        while (remain > 0)
        {
            if (!buf.hasRemaining())
            {
                buf.clear();
                int ret = channel.read(buf);
                buf.flip();

                if (ret < 0)
                {
                    if (len == remain)
                    {
                        return -1;
                    }
                    break;
                }
            }

            int size = remain;
            if (size > buf.remaining())
            {
                size = buf.remaining();
            }

            buf.get(b, off + len - remain, size);
            remain -= size;
        }

        return len - remain;
    }

    public boolean readBoolean() throws IOException
    {
        int ch = this.read();
        if (ch < 0)
        {
            throw new EOFException();
        }
        return ch != 0;
    }

    public byte readByte() throws IOException
    {
        int ch = this.read();
        if (ch < 0)
        {
            throw new EOFException();
        }
        return (byte)ch;
    }

    public int readUnsignedByte() throws IOException
    {
        int ch = this.read();
        if (ch < 0)
        {
            throw new EOFException();
        }
        return ch;
    }

    public short readShort() throws IOException
    {
        int ch1 = this.read();
        int ch2 = this.read();
        if ((ch1 | ch2) < 0)
        {
            throw new EOFException();
        }
        return (short)((ch1 << 8) + ch2);
    }

    public int readUnsignedShort() throws IOException
    {
        int ch1 = this.read();
        int ch2 = this.read();
        if ((ch1 | ch2) < 0)
        {
            throw new EOFException();
        }
        return (ch1 << 8) + (ch2 << 0);
    }

    public char readChar() throws IOException
    {
        int ch1 = this.read();
        int ch2 = this.read();
        if ((ch1 | ch2) < 0)
        {
            throw new EOFException();
        }
        return (char)((ch1 << 8) + ch2);
    }

    public int readInt() throws IOException
    {
        int ch1 = this.read();
        int ch2 = this.read();
        int ch3 = this.read();
        int ch4 = this.read();
        if ((ch1 | ch2 | ch3 | ch4) < 0)
        {
            throw new EOFException();
        }
        return (ch1 << 24) + (ch2 << 16) + (ch3 << 8) + ch4;
    }

    public long readLong() throws IOException
    {
        return ((long)(readInt()) << 32) + (readInt() & 0xFFFFFFFFL);
    }

    public float readFloat() throws IOException
    {
        return Float.intBitsToFloat(readInt());
    }

    public double readDouble() throws IOException
    {
        return Double.longBitsToDouble(readLong());
    }

    public String readString() throws IOException
    {
        int length = this.readShort();
        if (length == 0)
        {
            return "";
        }

        byte[] buffer = new byte[length];
        read(buffer);
        try
        {
            return new String(buffer, "UTF-8");
        }
        catch (java.io.UnsupportedEncodingException e)
        {
            throw new IOException("read string failed.");
        }
    }

    public long size() throws IOException
    {
        return channel.size();
    }

    public long position() throws IOException
    {
        return channel.position() - buf.remaining();
    }

    public void position(long pos) throws IOException
    {
        buf.limit(0);
        channel.position(pos);
    }

    public void clearBuffer()
    {
        buf.limit(0);
    }

    public void jump(long count) throws IOException
    {
        if (count < 0)
        {
            throw new IOException("can not jump back");
        }

        int remain = buf.remaining();
        if (remain >= count)
        {
            buf.position(buf.position() + (int)count);
        }
        else
        {
            long pos = channel.position() + count - remain;
            if (pos > channel.size())
            {
                throw new IOException("jump out of file");
            }

            channel.position(pos);
            buf.limit(0);
        }
    }
}