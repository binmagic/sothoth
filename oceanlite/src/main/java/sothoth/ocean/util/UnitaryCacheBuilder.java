package sothoth.ocean.util;

import com.github.benmanes.caffeine.cache.Caffeine;

import java.util.concurrent.TimeUnit;

public class UnitaryCacheBuilder<K, V>
{
    private long mainCacheMaximumSize;
    private long mainCacheExpireAfterAccessInMill;
    private boolean mainCacheRecordStats;
    private long nullCacheMaximumSize;
    private long nullCacheExpireAfterAccessInMill;
    private boolean nullCacheRecordStats;

    public UnitaryCacheBuilder<K, V> setMainCacheMaximumSize(long mainCacheMaximumSize)
    {
        this.mainCacheMaximumSize = mainCacheMaximumSize;
        return this;
    }

    public UnitaryCacheBuilder<K, V> setMainCacheExpireAfterAccess(long duration, TimeUnit unit)
    {
        this.mainCacheExpireAfterAccessInMill = unit.toMillis(duration);
        return this;
    }

    public UnitaryCacheBuilder<K, V> setMainCacheRecordStats(boolean mainCacheRecordStats)
    {
        this.mainCacheRecordStats = mainCacheRecordStats;
        return this;
    }

    public UnitaryCacheBuilder<K, V> setNullCacheMaximumSize(long nullCacheMaximumSize)
    {
        this.nullCacheMaximumSize = nullCacheMaximumSize;
        return this;
    }

    public UnitaryCacheBuilder<K, V> setNullCacheExpireAfterAccess(long duration, TimeUnit unit)
    {
        this.nullCacheExpireAfterAccessInMill = unit.toMillis(duration);
        return this;
    }

    public UnitaryCacheBuilder<K, V> setNullCacheRecordStats(boolean nullCacheRecordStats)
    {
        this.nullCacheRecordStats = nullCacheRecordStats;
        return this;
    }

    public UnitaryCache<K, V> build()
    {
        Caffeine<Object, Object> mainCacheBuilder = Caffeine.newBuilder().maximumSize(mainCacheMaximumSize)
                                                            .expireAfterAccess(mainCacheExpireAfterAccessInMill, TimeUnit.MILLISECONDS);
        if (mainCacheRecordStats)
        {
            mainCacheBuilder.recordStats();
        }

        Caffeine<Object, Object> nullCacheBuilder = Caffeine.newBuilder().maximumSize(nullCacheMaximumSize)
                                                            .expireAfterAccess(nullCacheExpireAfterAccessInMill, TimeUnit.MILLISECONDS);
        if (nullCacheRecordStats)
        {
            nullCacheBuilder.recordStats();
        }

        return new UnitaryCache<>(mainCacheBuilder.build(), nullCacheBuilder.build());
    }

}
