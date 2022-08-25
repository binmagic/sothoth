package sothoth.ocean.util;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;

public final class BufferedFileChannelWriter
{
    private byte[] buf = new byte[8192];
    private int count = 0;
    private FileChannel channel;

    private BufferedFileChannelWriter(FileChannel channel)
    {
        this.channel = channel;
    }

    public static BufferedFileChannelWriter wrap(FileChannel channel)
    {
        return new BufferedFileChannelWriter(channel);
    }

    public long position() throws IOException
    {
        return channel.position() + count;
    }

    public void write(int b) throws IOException
    {
        if (count >= buf.length)
        {
            flushBuffer();
        }
        buf[count++] = (byte)b;
    }

    public void write(byte[] b) throws IOException
    {
        write(b, 0, b.length);
    }

    public void write(byte[] b, int off, int len) throws IOException
    {
        if (len >= buf.length)
        {
            flushBuffer();
            channel.write(ByteBuffer.wrap(b, off, len));
            return;
        }
        if (len > buf.length - count)
        {
            flushBuffer();
        }
        System.arraycopy(b, off, buf, count, len);
        count += len;
    }

    public void writeBoolean(boolean v) throws IOException
    {
        write(v ? 1 : 0);
    }

    public void writeByte(int v) throws IOException
    {
        write(v);
    }

    public void writeShort(int v) throws IOException
    {
        write((v >>> 8) & 0xFF);
        write((v >>> 0) & 0xFF);
    }

    public void writeChar(int v) throws IOException
    {
        write((v >>> 8) & 0xFF);
        write((v >>> 0) & 0xFF);
    }

    public void writeInt(int v) throws IOException
    {
        write((v >>> 24) & 0xFF);
        write((v >>> 16) & 0xFF);
        write((v >>> 8) & 0xFF);
        write((v >>> 0) & 0xFF);
    }

    public void writeLong(long v) throws IOException
    {
        write((int)(v >>> 56) & 0xFF);
        write((int)(v >>> 48) & 0xFF);
        write((int)(v >>> 40) & 0xFF);
        write((int)(v >>> 32) & 0xFF);
        write((int)(v >>> 24) & 0xFF);
        write((int)(v >>> 16) & 0xFF);
        write((int)(v >>> 8) & 0xFF);
        write((int)(v >>> 0) & 0xFF);
    }

    public void writeFloat(float v) throws IOException
    {
        writeInt(Float.floatToIntBits(v));
    }

    public void writeDouble(double v) throws IOException
    {
        writeLong(Double.doubleToLongBits(v));
    }

    public void writeString(String v) throws IOException
    {
        try
        {
            byte[] buffer = v.getBytes("UTF-8");
            writeShort(buffer.length);
            if (buffer.length > 0)
            {
                write(buffer);
            }
        }
        catch (java.io.UnsupportedEncodingException e)
        {
            throw new IOException("write string failed.");
        }
    }

    public static int getStrSaveLength(String name)
    {
        try
        {
            byte[] buffer = name.getBytes("UTF-8");
            return buffer.length + 2;
        }
        catch (java.io.UnsupportedEncodingException e)
        {
            throw new RuntimeException();
        }
    }

    public void flush() throws IOException
    {
        flushBuffer();
        channel.force(false);
    }

    public void flushBuffer() throws IOException
    {
        if (count > 0)
        {
            channel.write(ByteBuffer.wrap(buf, 0, count));
            count = 0;
        }
    }
}