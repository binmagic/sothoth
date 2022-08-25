package sothoth.ocean.db.pagefile;

import sothoth.common.Octets;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public final class HashFile
{
    private static final int FILE_MAGIC = 0xAAAAAAAA;
    private static final byte DATA_MAGIC = (byte)0xBB;
    private static final byte FRAGMENT_MAGIC = (byte)0xCC;
    private static final int CURRENT_VERSION = 1;
    private static final int INITIAL_LEVEL = Page.PAGE_SIZE_SHIFT - 3;
    private static final float DEFAULT_SPLIT_LOAD_FACTOR = 0.75f;

    private static final long FILE_MAGIC_OFFSET = 0;
    private static final long FILE_VERSION_OFFSET = 4;
    private static final long FILE_LENGTH_OFFSET = 8;
    private static final long RECORD_NUM_OFFSET = 16;
    private static final long BUCKET_NUM_OFFSET = 24;
    private static final long SPLIT_HEAD_OFFSET = 32;
    private static final long NEXT_KEY_OFFSET = 40;
    private static final long DATA_START_OFFSET = Page.PAGE_SIZE;
    private static final long FRAGMENT_ENTRY_OFFSET = DATA_START_OFFSET - 256;
    private static final long HASH_ENTRY_OFFSET = FRAGMENT_ENTRY_OFFSET - 512;

    private static final int DATA_HEAD_SIZE = 16;
    private static final int MAX_KEY_LENGTH = 0xFFFF;
    private static final int MAX_VALUE_LENGTH = Integer.MAX_VALUE;
    private static final long MAX_LEVEL_BUCKET_NUM = 1L << 62;

    private int version;
    private long fileLength;
    private long recordNum;
    private long bucketNum;
    private float splitLoadFactor;
    private long splitThreshold;
    private long splitHead;
    private long prevLevelBucketNum;
    private long nextLevelBucketNum;
    private final ReadWriteLock rwLock;
    private final Lock readLock;
    private final Lock writeLock;
    private PageFile pageFile;
    private long nextKey;

    public HashFile(String path) throws IOException
    {
        this(path, PageFile.DEFAULT_CACHE_SIZE);
    }

    public HashFile(String path, int pageCacheSize) throws IOException
    {
        this(path, pageCacheSize, DEFAULT_SPLIT_LOAD_FACTOR);
    }

    public HashFile(String path, int pageCacheSize, float loadFactor) throws IOException
    {
        this(path, pageCacheSize, loadFactor, false);
    }

    public HashFile(String path, int pageCacheSize, boolean clear) throws IOException
    {
        this(path, pageCacheSize, DEFAULT_SPLIT_LOAD_FACTOR, clear);
    }

    public HashFile(String path, int pageCacheSize, float loadFactor, boolean clear) throws IOException
    {
        File file = new File(path);
        boolean newFile = !file.exists();
        if (!newFile && clear)
        {
            if (!file.delete())
            {
                throw new IOException("delete file " + file.getCanonicalPath() + " failed.");
            }

            newFile = true;
        }

        pageFile = new PageFile(file, pageCacheSize);

        if (newFile)
        {
            version = CURRENT_VERSION;
            fileLength = Page.PAGE_SIZE * 2;
            recordNum = 0;
            bucketNum = 1 << (INITIAL_LEVEL - 1);
            splitHead = 0;
            prevLevelBucketNum = bucketNum;
            nextLevelBucketNum = prevLevelBucketNum << 1;
            nextKey = 1;

            create();
        }
        else
        {
            init();
        }

        splitLoadFactor = loadFactor;
        splitThreshold = (long)(bucketNum * splitLoadFactor);

        rwLock = new ReentrantReadWriteLock();
        readLock = rwLock.readLock();
        writeLock = rwLock.writeLock();
    }

    public long getNextKey()
    {
        readLock.lock();
        try
        {
            return nextKey;
        }
        finally
        {
            readLock.unlock();
        }
    }

    public void setNextKey(long next) throws IOException
    {
        writeLock.lock();
        try
        {
            nextKey = next;
            pageFile.writeLong(NEXT_KEY_OFFSET, nextKey);
        }
        finally
        {
            writeLock.unlock();
        }
    }

    public long getAndAddNextKey()
    {
        writeLock.lock();
        try
        {
            return ++nextKey;
        }
        finally
        {
            writeLock.unlock();
        }
    }

    public void flushNextKey() throws IOException
    {
        writeLock.lock();
        try
        {
            pageFile.writeLong(NEXT_KEY_OFFSET, nextKey);
        }
        finally
        {
            writeLock.unlock();
        }
    }

    public long nextKey() throws IOException
    {
        writeLock.lock();
        try
        {
            pageFile.writeLong(NEXT_KEY_OFFSET, ++nextKey);
            return nextKey - 1;
        }
        finally
        {
            writeLock.unlock();
        }
    }

    public Octets find(Octets key) throws IOException
    {
        if (key.size() > MAX_KEY_LENGTH)
        {
            throw new RuntimeException(String.format("file %s key length %d exceed max %d.", pageFile.getPath(), key.size(), MAX_KEY_LENGTH));
        }

        key.arrange(true);

        readLock.lock();
        try
        {
            long bucket = getBucket(key.hash());
            long offset = pageFile.readLong(getBucketEntry(bucket));
            while (offset != 0)
            {
                if (pageFile.readByte(offset) != DATA_MAGIC)
                {
                    throw new RuntimeException(pageFile.getPath() + " error data magic");
                }

                byte[] buffer = getValue(offset + 10, key.getBytes(), key.size());
                if (buffer != null)
                {
                    return new Octets(buffer, Integer.MAX_VALUE);
                }

                offset = pageFile.readLong(offset + 2);
            }

            return null;
        }
        finally
        {
            readLock.unlock();
        }
    }

    public void put(Octets key, Octets value) throws IOException
    {
        if (key.size() > MAX_KEY_LENGTH)
        {
            throw new RuntimeException(String.format("file %s key length %d exceed max %d.", pageFile.getPath(), key.size(), MAX_KEY_LENGTH));
        }

        if (value.size() > MAX_VALUE_LENGTH)
        {
            throw new RuntimeException(String.format("file %s value length %d exceed max %d.", pageFile.getPath(), value.size(), MAX_VALUE_LENGTH));
        }

        key.arrange(true);
        value.arrange(true);

        writeLock.lock();
        try
        {
            long totalSize = key.size() + value.size() + DATA_HEAD_SIZE;
            long bucket = getBucket(key.hash());
            long bucketEntry = getBucketEntry(bucket);
            long offset = pageFile.readLong(bucketEntry);
            long prevNextOffset = bucketEntry;
            while (offset > 0)
            {
                if (pageFile.readByte(offset) != DATA_MAGIC)
                {
                    throw new RuntimeException(pageFile.getPath() + " error data magic");
                }

                byte[] tmp = getValue(offset + 10, key.getBytes(), key.size());
                if (tmp == null)
                {
                    prevNextOffset = offset + 2;
                    offset = pageFile.readLong(prevNextOffset);
                    continue;
                }

                long blockSize = 1L << pageFile.readByte(offset + 1);
                if (totalSize <= blockSize)
                {
                    pageFile.writeInt(offset + 12, value.size());
                    pageFile.write(offset + 16 + key.size(), value.getBytes(), 0, value.size());
                    return;
                }
                else
                {
                    --recordNum;
                    long next = pageFile.readLong(offset + 2);
                    pageFile.writeLong(prevNextOffset, next);
                    addFragment(offset);
                    break;
                }
            }

            offset = allocDataBlock(totalSize);
            long blockSize = fillDataBlock(offset, key.getBytes(), key.size(), value.getBytes(), value.size());
            if (offset == fileLength)
            {
                fileLength += blockSize;
                pageFile.writeLong(FILE_LENGTH_OFFSET, fileLength);
            }

            long next = pageFile.readLong(bucketEntry);
            pageFile.writeLong(bucketEntry, offset);
            pageFile.writeLong(offset + 2, next);
            pageFile.writeLong(RECORD_NUM_OFFSET, ++recordNum);

            while (recordNum > splitThreshold && split())
            {
            }
        }
        finally
        {
            writeLock.unlock();
        }
    }

    public boolean remove(Octets key) throws IOException
    {
        if (key.size() > MAX_KEY_LENGTH)
        {
            throw new RuntimeException(String.format("file %s key length %d exceed max %d.", pageFile.getPath(), key.size(), MAX_KEY_LENGTH));
        }

        key.arrange(true);

        writeLock.lock();
        try
        {
            long bucket = getBucket(key.hash());
            long lastOffset = getBucketEntry(bucket);
            long offset = pageFile.readLong(lastOffset);
            while (offset != 0)
            {
                if (pageFile.readByte(offset) != DATA_MAGIC)
                {
                    throw new RuntimeException(pageFile.getPath() + " error data magic");
                }

                long next = pageFile.readLong(offset + 2);
                byte[] buffer = getValue(offset + 10, key.getBytes(), key.size());
                if (buffer != null)
                {
                    pageFile.writeLong(lastOffset, next);
                    pageFile.writeLong(RECORD_NUM_OFFSET, --recordNum);
                    addFragment(offset);
                    return true;
                }

                lastOffset = offset + 2;
                offset = next;
            }

            return false;
        }
        finally
        {
            writeLock.unlock();
        }
    }

    public long getRecordNum()
    {
        readLock.lock();
        try
        {
            return recordNum;
        }
        finally
        {
            readLock.unlock();
        }
    }

    public long getBucketNum()
    {
        readLock.lock();
        try
        {
            return bucketNum;
        }
        finally
        {
            readLock.unlock();
        }
    }

    public PageFile getPageFile()
    {
        return pageFile;
    }

    public void flush() throws IOException
    {
        flush(true);
    }

    public void flush(boolean force) throws IOException
    {
        boolean changed = false;
        readLock.lock();
        try
        {
            changed = pageFile.flushDirtyPages(force);
        }
        finally
        {
            readLock.unlock();
        }

        if (changed)
        {
            writeLock.lock();
            try
            {
                pageFile.finishFlushDirtyPages();
            }
            finally
            {
                writeLock.unlock();
            }
        }
    }

    public void close() throws IOException
    {
        writeLock.lock();
        try
        {
            pageFile.close();
        }
        finally
        {
            writeLock.unlock();
        }
    }

    public void traverse(Visitor visitor) throws Exception
    {
        readLock.lock();
        try
        {
            Map<Long, Long> bucketEntrys = new HashMap<Long, Long>();
            bucketEntrys.put(DATA_START_OFFSET, 16L);
            for (int i = 1; i < 64; ++i)
            {
                long entry = pageFile.readLong(HASH_ENTRY_OFFSET + (i << 3));
                if (entry == 0)
                {
                    break;
                }

                bucketEntrys.put(entry, 1L << (i + 3));
            }

            long position = DATA_START_OFFSET;
            while (position < fileLength)
            {
                Long bucketEntrySize = bucketEntrys.get(position);
                if (bucketEntrySize != null)
                {
                    position += bucketEntrySize;
                    continue;
                }

                byte magic = pageFile.readByte(position);
                if (magic != DATA_MAGIC && magic != FRAGMENT_MAGIC)
                {
                    throw new RuntimeException(String.format("%s error magic %d on postion %d", pageFile.getPath(), magic, position));
                }

                int sizePower = pageFile.readUnsignedByte(position + 1);

                if (magic == DATA_MAGIC)
                {
                    int keyLength = pageFile.readUnsignedShort(position + 10);
                    byte[] key = new byte[keyLength];
                    pageFile.read(position + 16, key);
                    int valueSize = pageFile.readInt(position + 12);
                    if (valueSize > 0)
                    {
                        byte[] value = new byte[valueSize];
                        pageFile.read(position + 16 + keyLength, value);
                        visitor.visit(key, value);
                    }
                }

                position += 1 << sizePower;
            }
        }
        finally
        {
            readLock.unlock();
        }
    }

    public void traverseByBucket(Visitor visitor) throws Exception
    {
        readLock.lock();
        try
        {
            for (long bucket = 0; bucket < bucketNum; ++bucket)
            {
                try
                {
                    visitBucket(bucket, visitor);
                }
                catch (Exception e)
                {
                    e.printStackTrace();
                }
            }
        }
        finally
        {
            readLock.unlock();
        }
    }

    @SuppressWarnings("checkstyle:HiddenField")
    public boolean check() throws Exception
    {
        readLock.lock();
        try
        {
            int magic = pageFile.readInt(FILE_MAGIC_OFFSET);
            if (magic != FILE_MAGIC)
            {
                System.out.println("wrong file magic: " + magic);
                return false;
            }

            System.out.println("file magic ok");
            System.out.println("version: " + pageFile.readInt(FILE_VERSION_OFFSET));
            System.out.println("fileLength: " + pageFile.readLong(FILE_LENGTH_OFFSET));
            System.out.println("recordNum: " + pageFile.readLong(RECORD_NUM_OFFSET));
            System.out.println("bucketNum: " + pageFile.readLong(BUCKET_NUM_OFFSET));
            System.out.println("splitHead: " + pageFile.readLong(SPLIT_HEAD_OFFSET));
            System.out.println("prevLevelBucketNum: " + prevLevelBucketNum);
            System.out.println("nextLevelBucketNum: " + nextLevelBucketNum);
            System.out.println("nextKey: " + pageFile.readLong(NEXT_KEY_OFFSET));
            long bucketNum = pageFile.readLong(BUCKET_NUM_OFFSET);

            long totalRecordNum = 0;
            for (long bucket = 0; bucket < bucketNum; ++bucket)
            {
                long ret = checkBucket(bucket);
                if (ret < 0)
                {
                    System.out.println(String.format("%s check bucket: %d error ", pageFile.getPath(), bucket));
                    return false;
                }

                totalRecordNum += ret;
            }

            if (totalRecordNum != pageFile.readLong(RECORD_NUM_OFFSET))
            {
                System.out.println(String.format("%s check record num %d error", pageFile.getPath(), totalRecordNum));
                return false;
            }

            for (int i = 1; i <= 32; ++i)
            {
                if (!checkFragments(i))
                {
                    System.out.println(String.format("%s check fragment sizePower: %d error ", pageFile.getPath(), i));
                    return false;
                }
            }
        }
        finally
        {
            readLock.unlock();
        }

        return true;
    }

    @Override
    public String toString()
    {
        readLock.lock();
        try
        {
            return "[recordNum=" + recordNum + ",hashBucketNum=" + bucketNum + "]";
        }
        finally
        {
            readLock.unlock();
        }
    }

    private void create() throws IOException
    {
        pageFile.writeInt(FILE_MAGIC_OFFSET, FILE_MAGIC);
        pageFile.writeInt(FILE_VERSION_OFFSET, version);
        pageFile.writeLong(FILE_LENGTH_OFFSET, fileLength);
        pageFile.writeLong(RECORD_NUM_OFFSET, recordNum);
        pageFile.writeLong(BUCKET_NUM_OFFSET, bucketNum);
        pageFile.writeLong(SPLIT_HEAD_OFFSET, splitHead);
        pageFile.writeLong(NEXT_KEY_OFFSET, nextKey);
        long offset = HASH_ENTRY_OFFSET;
        pageFile.writeLong(offset, DATA_START_OFFSET);
        int i = 1;
        for (; i < INITIAL_LEVEL; ++i)
        {
            offset += 8;
            pageFile.writeLong(offset, DATA_START_OFFSET + (1L << i) * 8);
        }

        for (; i < 64; ++i)
        {
            offset += 8;
            pageFile.writeLong(offset, 0L);
        }

        pageFile.writeByte(fileLength - 1, 0);
        pageFile.flush(true);
    }

    private void init() throws IOException
    {
        if (pageFile.readInt(FILE_MAGIC_OFFSET) != FILE_MAGIC)
        {
            throw new IOException(pageFile.getPath() + " not a hash file.");
        }

        version = pageFile.readInt(FILE_VERSION_OFFSET);
        fileLength = pageFile.readLong(FILE_LENGTH_OFFSET);
        recordNum = pageFile.readLong(RECORD_NUM_OFFSET);
        bucketNum = pageFile.readLong(BUCKET_NUM_OFFSET);
        splitHead = pageFile.readLong(SPLIT_HEAD_OFFSET);
        nextKey = pageFile.readLong(NEXT_KEY_OFFSET);

        nextLevelBucketNum = 1L << INITIAL_LEVEL;
        for (int i = INITIAL_LEVEL; i < 64; ++i)
        {
            long entry = pageFile.readLong(HASH_ENTRY_OFFSET + i * 8);
            if (entry == 0)
            {
                break;
            }

            nextLevelBucketNum = 1L << (i + 1);
        }

        prevLevelBucketNum = nextLevelBucketNum >> 1;
    }

    private boolean split() throws IOException
    {
        if (bucketNum >= nextLevelBucketNum && nextLevelBucketNum < MAX_LEVEL_BUCKET_NUM)
        {
            prevLevelBucketNum = nextLevelBucketNum;
            nextLevelBucketNum <<= 1;
            splitHead = 0;
            pageFile.writeLong(SPLIT_HEAD_OFFSET, splitHead);
            int power = roundUpPower(prevLevelBucketNum);
            pageFile.writeLong(HASH_ENTRY_OFFSET + power * 8, fileLength);
            fileLength += prevLevelBucketNum * 8;
            pageFile.writeLong(FILE_LENGTH_OFFSET, fileLength);
            pageFile.writeByte(fileLength - 1, 0);
        }

        if (splitHead >= prevLevelBucketNum)
        {
            return false;
        }

        long newBucket = splitHead + prevLevelBucketNum;
        pageFile.writeLong(getBucketEntry(newBucket), 0L);

        long lastOffset = getBucketEntry(splitHead);
        long offset = pageFile.readLong(lastOffset);
        while (offset != 0)
        {
            if (pageFile.readByte(offset) != DATA_MAGIC)
            {
                throw new RuntimeException(pageFile.getPath() + " error data magic");
            }

            long next = pageFile.readLong(offset + 2);

            int keyLength = pageFile.readUnsignedShort(offset + 10);
            byte[] tmp = new byte[keyLength];
            pageFile.read(offset + 16, tmp);
            Octets oc = new Octets(tmp, Integer.MAX_VALUE);
            if ((oc.hash() % nextLevelBucketNum) != splitHead)
            {
                pageFile.writeLong(lastOffset, next);
                addToBucket(newBucket, offset);
            }
            else
            {
                lastOffset = offset + 2;
            }

            offset = next;
        }

        pageFile.writeLong(BUCKET_NUM_OFFSET, ++bucketNum);
        pageFile.writeLong(SPLIT_HEAD_OFFSET, ++splitHead);
        splitThreshold = (long)(bucketNum * splitLoadFactor);
        return true;
    }

    private long getBucket(long hash)
    {
        long bucket = hash % prevLevelBucketNum;
        return (bucket < splitHead) ? (hash % nextLevelBucketNum) : bucket;
    }

    private long getBucketEntry(long bucket) throws IOException
    {
        int power = roundUpPower(bucket + 1) - 1;
        long levelEntry = pageFile.readLong(HASH_ENTRY_OFFSET + power * 8);
        return power == 0 ? levelEntry + bucket * 8 : levelEntry + (bucket - (1L << power)) * 8;
    }

    private byte[] getValue(long offset, byte[] key, int keyLength) throws IOException
    {
        if (keyLength != pageFile.readUnsignedShort(offset))
        {
            return null;
        }

        byte[] tmp = new byte[keyLength];
        pageFile.read(offset + 6, tmp);
        if (!comp(key, tmp, keyLength))
        {
            return null;
        }

        int valueSize = pageFile.readInt(offset + 2);
        byte[] value = new byte[valueSize];
        pageFile.read(offset + 6 + keyLength, value);
        return value;
    }

    private long fillDataBlock(long offset, byte[] key, int keyLength, byte[] value, int valueLength) throws IOException
    {
        pageFile.writeByte(offset, DATA_MAGIC);
        long totalSize = keyLength + valueLength + DATA_HEAD_SIZE;
        int sizePower = roundUpPower(totalSize);
        pageFile.writeByte(offset + 1, sizePower);
        pageFile.writeLong(offset + 2, 0);
        pageFile.writeShort(offset + 10, keyLength);
        pageFile.writeInt(offset + 12, valueLength);
        pageFile.write(offset + 16, key, 0, keyLength);
        pageFile.write(offset + 16 + keyLength, value, 0, valueLength);
        long blockSize = 1L << sizePower;
        if (blockSize > totalSize)
        {
            pageFile.write(offset + totalSize, new byte[(int)(blockSize - totalSize)]);
        }
        return blockSize;
    }

    private long allocDataBlock(long size) throws IOException
    {
        int power = roundUpPower(size);
        long fragEntry = getFragmentEntry(power);
        long offset = pageFile.readLong(fragEntry);
        if (offset != 0)
        {
            if (pageFile.readByte(offset) != FRAGMENT_MAGIC)
            {
                throw new RuntimeException(pageFile.getPath() + " error fragment magic");
            }

            int sizePower = pageFile.readByte(offset + 1);
            if (sizePower != power)
            {
                throw new RuntimeException(pageFile.getPath() + " error size power : " + sizePower);
            }

            long next = pageFile.readLong(offset + 2);
            pageFile.writeLong(fragEntry, next);
            return offset;
        }

        return fileLength;
    }

    private void addToBucket(long bucket, long dataOffset) throws IOException
    {
        long bucketEntry = getBucketEntry(bucket);
        long firstOffset = pageFile.readLong(bucketEntry);
        pageFile.writeLong(bucketEntry, dataOffset);
        pageFile.writeLong(dataOffset + 2, firstOffset);
    }

    private void addFragment(long dataOffset) throws IOException
    {
        pageFile.writeByte(dataOffset, FRAGMENT_MAGIC);
        int sizePower = pageFile.readUnsignedByte(dataOffset + 1);
        long fragEntryPos = getFragmentEntry(sizePower);
        long fragHead = pageFile.readLong(fragEntryPos);
        pageFile.writeLong(fragEntryPos, dataOffset);
        pageFile.writeLong(dataOffset + 2, fragHead);
    }

    @SuppressWarnings("checkstyle:HiddenField")
    private long checkBucket(long bucket) throws Exception
    {
        long recordNum = 0;
        long offset = pageFile.readLong(getBucketEntry(bucket));
        while (offset != 0)
        {
            byte magic = pageFile.readByte(offset);
            if (magic != DATA_MAGIC)
            {
                System.out.println(pageFile.getPath() + " wrong data magic: " + magic + " at offset: " + offset);
                return -1L;
            }

            int size = 1 << pageFile.readByte(offset + 1);
            int keySize = pageFile.readUnsignedShort(offset + 10);
            int valueSize = pageFile.readInt(offset + 12);
            if (keySize + valueSize + DATA_HEAD_SIZE > size)
            {
                System.out.println(pageFile.getPath() + " data block size not match, offset: " + offset);
                return -1L;
            }

            ++recordNum;
            offset = pageFile.readLong(offset + 2);
        }
        return recordNum;
    }

    private boolean checkFragments(int sizePower) throws Exception
    {
        long offset = getFragmentEntry(sizePower);
        while ((offset = pageFile.readLong(offset)) != 0)
        {
            byte magic = pageFile.readByte(offset);
            if (magic != FRAGMENT_MAGIC)
            {
                System.out.println(pageFile.getPath() + " wrong fragment magic: " + magic + " at offset: " + offset);
                return false;
            }

            if (pageFile.readByte(offset + 1) != sizePower)
            {
                System.out.println(pageFile.getPath() + " error size power : " + sizePower);
                return false;
            }

            offset += 2;
        }

        return true;
    }

    private boolean visitBucket(long bucket, Visitor visitor) throws Exception
    {
        long offset = pageFile.readLong(getBucketEntry(bucket));
        while (offset != 0)
        {
            byte magic = pageFile.readByte(offset);
            if (magic != DATA_MAGIC)
            {
                throw new RuntimeException(pageFile.getPath() + " wrong data magic: " + magic + " at offset: " + offset);
            }

            int keySize = pageFile.readUnsignedShort(offset + 10);
            int valueSize = pageFile.readInt(offset + 12);
            if (valueSize > 0)
            {
                byte[] key = new byte[keySize];
                pageFile.read(offset + 16, key);
                byte[] value = new byte[valueSize];
                pageFile.read(offset + 16 + keySize, value);
                visitor.visit(key, value);
            }
            offset = pageFile.readLong(offset + 2);
        }

        return true;
    }

    private static long getFragmentEntry(int sizePower)
    {
        return FRAGMENT_ENTRY_OFFSET + (sizePower - 1) * 8L;
    }

    private static int roundUpPower(long v)
    {
        int power = 1;
        while ((0x01L << power) < v)
        {
            ++power;
        }
        return power;
    }

    private static boolean comp(byte[] a, byte[] a2, int length)
    {
        for (int i = 0; i < length; i++)
        {
            if (a[i] != a2[i])
            {
                return false;
            }
        }

        return true;
    }

    public interface Visitor
    {
        void visit(byte[] key, byte[] value) throws Exception;
    }
}
