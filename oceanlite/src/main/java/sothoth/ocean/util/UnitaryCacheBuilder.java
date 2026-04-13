package sothoth.ocean.util;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalListener;

import java.util.concurrent.TimeUnit;

public class UnitaryCacheBuilder<K, V>
{
    private int mainInitialCapacity;
    private long mainCacheMaximumSize;
    private long mainCacheExpireAfterAccessInMill;
    private boolean mainCacheRecordStats;

    private int nullInitialCapacity;
    private long nullCacheMaximumSize;
    private long nullCacheExpireAfterAccessInMill;
    private boolean nullCacheRecordStats;

    private RemovalListener<?, ?> evictionListener;

    public UnitaryCacheBuilder<K, V> setMainInitialCapacity(int mainInitialCapacity)
    {
        this.mainInitialCapacity = mainInitialCapacity;
        return this;
    }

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

    public UnitaryCacheBuilder<K, V> setNullInitialCapacity(int nullInitialCapacity)
    {
        this.nullInitialCapacity = nullInitialCapacity;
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

    public UnitaryCacheBuilder<K, V> setEvictionListener(RemovalListener<?, ?> evictionListener)
    {
        this.evictionListener = evictionListener;
        return this;
    }

    public UnitaryCache<K, V> build()
    {
        Caffeine<Object, Object> mainCacheBuilder = Caffeine.newBuilder();
        mainCacheBuilder.maximumSize(mainCacheMaximumSize).initialCapacity(mainInitialCapacity)
                .expireAfterAccess(mainCacheExpireAfterAccessInMill, TimeUnit.MILLISECONDS);
        if (mainCacheRecordStats)
        {
            mainCacheBuilder.recordStats();
            mainCacheBuilder.evictionListener(evictionListener);
        }

        Caffeine<Object, Object> nullCacheBuilder = Caffeine.newBuilder();
        nullCacheBuilder.maximumSize(nullCacheMaximumSize).initialCapacity(nullInitialCapacity)
                .expireAfterAccess(nullCacheExpireAfterAccessInMill, TimeUnit.MILLISECONDS);
        if (nullCacheRecordStats)
        {
            nullCacheBuilder.recordStats();
            nullCacheBuilder.evictionListener(evictionListener);
        }

        return new UnitaryCache<>(mainCacheBuilder.build(), nullCacheBuilder.build());
    }
}
