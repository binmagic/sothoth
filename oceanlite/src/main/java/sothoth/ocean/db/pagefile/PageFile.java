package sothoth.ocean.db.pagefile;

import sothoth.ocean.util.ConcurrentLRU;

import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class PageFile
{
    public static final int DEFAULT_CACHE_SIZE = 128;
    private static final ByteBuffer BLANK_PAGE = ByteBuffer.wrap(new byte[Page.PAGE_SIZE]);

    private final String filePath;
    private final RandomAccessFile writeFile;
    private final FileChannel writeChannel;
    private final RandomAccessFile readFile;
    private final FileChannel readChannel;
    private final ConcurrentLRU<Long, Page> cache;
    private final HashMap<Long, Page> dirtyPages;

    PageFile(String filePath) throws IOException
    {
        this(new File(filePath));
    }

    PageFile(File file) throws IOException
    {
        this(file, DEFAULT_CACHE_SIZE);
    }

    PageFile(String filePath, int cacheSize) throws IOException
    {
        this(new File(filePath), cacheSize);
    }

    PageFile(File file, int cacheSize) throws IOException
    {
        if (!file.exists())
        {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists())
            {
                parent.mkdirs();
            }

            if (!file.createNewFile())
            {
                throw new IOException("create file " + file.getCanonicalPath() + " failed.");
            }
        }

        filePath = file.getCanonicalPath();

        if (!file.isFile())
        {
            throw new IOException(filePath + " not a file.");
        }

        if (!file.canRead())
        {
            throw new IOException("can not read file " + filePath + ".");
        }

        if (!file.canWrite())
        {
            throw new IOException("can not write file " + filePath + ".");
        }

        cache = new ConcurrentLRU<Long, Page>(cacheSize);
        writeFile = new RandomAccessFile(file, "rw");
        writeChannel = writeFile.getChannel();
        readFile = new RandomAccessFile(file, "r");
        readChannel = readFile.getChannel();
        dirtyPages = new HashMap<Long, Page>();
    }

    public final String getPath()
    {
        return this.filePath;
    }

    public final int read(long pos, byte[] b) throws IOException
    {
        return read(pos, b, 0, b.length);
    }

    private int read(long pos) throws IOException
    {
        long pageIndex = pos >> Page.PAGE_SIZE_SHIFT;
        int pageOffset = (int)(pos & Page.PAGE_SIZE_MASK);
        Page page = readPage(pageIndex);
        if (page == null)
        {
            return -1;
        }

        byte b = page.data[pageOffset];
        return b >= 0 ? b : 256 + b;
    }

    public final int read(long pos, byte[] b, int off, int len) throws IOException
    {
        int remain = len;
        long pageIndex = pos >> Page.PAGE_SIZE_SHIFT;
        int pageOffset = (int)(pos & Page.PAGE_SIZE_MASK);
        while (remain > 0)
        {
            Page page = readPage(pageIndex);
            if (page == null)
            {
                break;
            }

            int num = Page.PAGE_SIZE - pageOffset;
            if (num > remain)
            {
                num = remain;
            }

            System.arraycopy(page.data, pageOffset, b, off + len - remain, num);

            remain -= num;
            ++pageIndex;
            pageOffset = 0;
        }

        return remain == len ? -1 : len - remain;
    }

    public final byte readByte(long pos) throws IOException
    {
        int ch = read(pos);
        if (ch < 0)
        {
            throw new EOFException();
        }
        return (byte)ch;
    }

    public final int readUnsignedByte(long pos) throws IOException
    {
        int ch = this.read(pos);
        if (ch < 0)
        {
            throw new EOFException();
        }
        return ch;
    }

    public final short readShort(long pos) throws IOException
    {
        int ch1 = read(pos);
        int ch2 = read(pos + 1);
        if ((ch1 | ch2) < 0)
        {
            throw new EOFException();
        }
        return (short)((ch1 << 8) + (ch2 << 0));
    }

    public final int readUnsignedShort(long pos) throws IOException
    {
        int ch1 = this.read(pos);
        int ch2 = this.read(pos + 1);
        if ((ch1 | ch2) < 0)
        {
            throw new EOFException();
        }
        return (ch1 << 8) + (ch2 << 0);
    }

    public final int readInt(long pos) throws IOException
    {
        int ch1 = read(pos);
        int ch2 = read(pos + 1);
        int ch3 = read(pos + 2);
        int ch4 = read(pos + 3);
        if ((ch1 | ch2 | ch3 | ch4) < 0)
        {
            throw new EOFException();
        }
        return (ch1 << 24) + (ch2 << 16) + (ch3 << 8) + ch4;
    }

    public final float readFloat(long pos) throws IOException
    {
        return Float.intBitsToFloat(readInt(pos));
    }

    public final long readLong(long pos) throws IOException
    {
        return ((long)(readInt(pos)) << 32) + (readInt(pos + 4) & 0xFFFFFFFFL);
    }

    public final Page readPage(long pageIndex) throws IOException
    {
        Page page = getCachedPage(pageIndex);
        if (page != null)
        {
            return page;
        }

        page = readPageFromFile(pageIndex);
        if (page == null)
        {
            return null;
        }

        Page old = cache.putIfAbsent(pageIndex, page);
        return old == null ? page : old;
    }

    public final void write(long pos, byte[] b) throws IOException
    {
        write(pos, b, 0, b.length);
    }

    private void write(long pos, int b) throws IOException
    {
        long pageIndex = pos >> Page.PAGE_SIZE_SHIFT;
        int pageOffset = (int)(pos & Page.PAGE_SIZE_MASK);
        Page page = readPage(pageIndex);
        if (page == null)
        {
            page = new Page();
            cache.put(pageIndex, page);
        }
        page.data[pageOffset] = (byte)b;
        dirtyPages.put(pageIndex, page);
    }

    public final void write(long pos, byte[] b, int off, int len) throws IOException
    {
        int remain = len;
        long pageIndex = pos >> Page.PAGE_SIZE_SHIFT;
        int pageOffset = (int)(pos & Page.PAGE_SIZE_MASK);
        while (remain > 0)
        {
            Page page = readPage(pageIndex);
            if (page == null)
            {
                page = new Page();
                cache.put(pageIndex, page);
            }

            int num = Page.PAGE_SIZE - pageOffset;
            if (num > remain)
            {
                num = remain;
            }

            System.arraycopy(b, off + len - remain, page.data, pageOffset, num);
            dirtyPages.put(pageIndex, page);

            remain -= num;
            ++pageIndex;
            pageOffset = 0;
        }
    }

    public final void writeByte(long pos, int v) throws IOException
    {
        write(pos, v);
    }

    public final void writeShort(long pos, int v) throws IOException
    {
        write(pos, (v >>> 8) & 0xFF);
        write(pos + 1, (v >>> 0) & 0xFF);
    }

    public final void writeInt(long pos, int v) throws IOException
    {
        write(pos, (v >>> 24) & 0xFF);
        write(pos + 1, (v >>> 16) & 0xFF);
        write(pos + 2, (v >>> 8) & 0xFF);
        write(pos + 3, (v >>> 0) & 0xFF);
    }

    public final void writeFloat(Long pos, float v) throws IOException
    {
        writeInt(pos, Float.floatToIntBits(v));
    }

    public final void writeLong(long pos, long v) throws IOException
    {
        write(pos, (int)(v >>> 56) & 0xFF);
        write(pos + 1, (int)(v >>> 48) & 0xFF);
        write(pos + 2, (int)(v >>> 40) & 0xFF);
        write(pos + 3, (int)(v >>> 32) & 0xFF);
        write(pos + 4, (int)(v >>> 24) & 0xFF);
        write(pos + 5, (int)(v >>> 16) & 0xFF);
        write(pos + 6, (int)(v >>> 8) & 0xFF);
        write(pos + 7, (int)(v >>> 0) & 0xFF);
    }

    public final void writePage(long pageIndex, Page page) throws IOException
    {
        cache.put(pageIndex, page);
        dirtyPages.put(pageIndex, page);
    }

    public final void writePages(Map<Long, Page> pages) throws IOException
    {
        cache.putAll(pages);
        dirtyPages.putAll(pages);
    }

    public final long fileLength() throws IOException
    {
        return readChannel.size();
    }

    public final void flush() throws IOException
    {
        flush(true);
    }

    public final void flush(boolean force) throws IOException
    {
        if (flushDirtyPages(force))
        {
            finishFlushDirtyPages();
        }
    }

    public final void close() throws IOException
    {
        flush();
        writeChannel.close();
        writeFile.close();
        readChannel.close();
        readFile.close();
    }

    final Map<Long, Page> getDirtyPages()
    {
        return new HashMap<Long, Page>(dirtyPages);
    }

    final boolean flushDirtyPages(boolean force) throws IOException
    {
        if (dirtyPages.size() > 0)
        {
            List<Long> pages = new ArrayList<Long>();
            pages.addAll(dirtyPages.keySet());
            Collections.sort(pages);
            for (final long pageIndex : pages)
            {
                final Page page = dirtyPages.get(pageIndex);
                final long pos = pageIndex * Page.PAGE_SIZE;

                while (pos > writeChannel.size())
                {
                    BLANK_PAGE.clear();
                    writeChannel.write(BLANK_PAGE, writeChannel.size());
                }

                writeChannel.write(ByteBuffer.wrap(page.data), pos);
            }
        }

        if (force)
        {
            writeChannel.force(false);
        }

        return dirtyPages.size() > 0;
    }

    final void finishFlushDirtyPages() throws IOException
    {
        dirtyPages.clear();
    }

    final void force() throws IOException
    {
        writeChannel.force(false);
    }

    private Page getCachedPage(long pageIndex)
    {
        Page page = dirtyPages.get(pageIndex);
        if (page != null)
        {
            return page;
        }

        page = cache.get(pageIndex);
        if (page != null)
        {
            return page;
        }

        return null;
    }

    private Page readPageFromFile(long pageIndex) throws IOException
    {
        long fp = pageIndex * Page.PAGE_SIZE;
        Page page = new Page();
        int ret = readChannel.read(ByteBuffer.wrap(page.data), fp);
        if (ret == -1)
        {
            return null;
        }

        if (ret != Page.PAGE_SIZE)
        {
            throw new IOException("read " + filePath + " page " + pageIndex + " error.");
        }

        return page;
    }
}
