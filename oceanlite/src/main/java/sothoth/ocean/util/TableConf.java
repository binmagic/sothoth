package sothoth.ocean.util;

import sothoth.ocean.base.Utils;

import org.w3c.dom.Element;

public final class TableConf
{
    public static final int DEFAULT_RECORD_CACHE_SIZE = 10000;
    public static final int DEFAULT_PAGE_CACHE_SIZE = 256;
    public static final int DEFAULT_HASH_BUCKET_NUM = 10000;

    public final int id;
    public final String name;
    public final String lockName;
    public final String persist;
    public final int recordCacheSize;
    public final int pageCacheSize;

    public TableConf(Element element)
    {
        id = Utils.getIntValue(element, "id", -1);
        name = element.getAttribute("name").toLowerCase();
        String lock = element.getAttribute("lock_name").toLowerCase();
        lockName = lock.isEmpty() ? name.toLowerCase() : lock;
        persist = element.getAttribute("persist").toLowerCase();
        recordCacheSize = Utils.getIntValue(element, "record_cache", DEFAULT_RECORD_CACHE_SIZE);
        pageCacheSize = Utils.getIntValue(element, "page_cache", DEFAULT_PAGE_CACHE_SIZE);
    }
}
