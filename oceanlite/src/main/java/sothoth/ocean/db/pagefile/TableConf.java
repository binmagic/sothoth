package sothoth.ocean.db.pagefile;

import sothoth.ocean.base.Utils;

import org.w3c.dom.Element;

final class TableConf
{
    static final int DEFAULT_RECORD_CACHE_SIZE = 10000;
    static final int DEFAULT_PAGE_CACHE_SIZE = 256;
    static final int DEFAULT_HASH_BUCKET_NUM = 10000;

    final int id;
    final String name;
    final String lockName;
    final String persist;
    final int recordCacheSize;
    final int pageCacheSize;

    TableConf(Element element)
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
