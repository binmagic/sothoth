package sothoth.ocean.db;

/**
 * 缓存参数辅助计算器。在系统配置和个性化配置之间，取较大值
 */
public class CacheAssist
{
    /**
     * 缓存最大条数的系统配置
     */
    private final int maxCacheSize;
    /**
     * 缓存过期时间的系统配置，单位是分钟
     */
    private final int cacheExpireMinutes;

    public CacheAssist(int maxCacheSize, int expireMinutes)
    {
        this.maxCacheSize = maxCacheSize;
        this.cacheExpireMinutes = expireMinutes;
    }

    public int calcMaxCacheSize(int tableMaxSize)
    {
        return Math.max(maxCacheSize, tableMaxSize);
    }

    public int calcCacheExpireMinutes(int tableExpireMinutes)
    {
        return Math.max(cacheExpireMinutes, tableExpireMinutes);
    }
}
