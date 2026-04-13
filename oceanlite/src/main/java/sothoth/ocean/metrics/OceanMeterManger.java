package sothoth.ocean.metrics;

import com.github.benmanes.caffeine.cache.Cache;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.binder.cache.CaffeineCacheMetrics;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class OceanMeterManger
{
    private static OceanMeterProvider PROVIDER = () -> null;

    /**
     * key: data operation type, value: (key: collectionName, value: Counter)
     */
    private static final Map<String, Map<String, Counter>> COUNTER_MAP = new HashMap<>();

    public static void setProvider(OceanMeterProvider oceanMeterProvider)
    {
        PROVIDER = oceanMeterProvider;
    }

    public static MeterRegistry meterRegistry()
    {
        return PROVIDER.getInstance();
    }

    static
    {
        for (DataOperation type : DataOperation.values())
        {
            COUNTER_MAP.put(type.name().toLowerCase(), new ConcurrentHashMap<>());
        }
    }

    /**
     * 数据增删改查次数的打点
     *
     * @param type 数据操作类型
     * @param collectionName 集合名称
     */
    public static void metric(DataOperation type, String collectionName)
    {
        MeterRegistry registry = meterRegistry();
        if (registry == null)
        {
            return;
        }
        String typeKey = type.name().toLowerCase();
        COUNTER_MAP.get(typeKey).computeIfAbsent(collectionName, k -> registerCounter(registry, typeKey, collectionName)).increment();
    }

    /**
     * 注册一个Counter，标签包括type和collection
     *
     * @param registry MeterRegistry实例
     * @param typeKey 数据操作类型的字符串形式（如"insert"、"update"等）
     * @param collectionName 集合名称
     * @return 注册好的Counter实例
     */
    private static Counter registerCounter(MeterRegistry registry, String typeKey, String collectionName)
    {
        return registry.counter("mongo", List.of(Tag.of("type", typeKey), Tag.of("collection", collectionName)));
    }

    /**
     * 注册一个Gauge，标签包括name，值为cache的estimatedSize
     *
     * @param collectionName 集合名称
     * @param cache 缓存对象
     */
    public static void registerTableCache(String collectionName, Cache<?, ?> cache)
    {
        MeterRegistry registry = meterRegistry();
        if (registry == null)
        {
            return;
        }
        CaffeineCacheMetrics.monitor(registry, cache, "ocean.cache", Tags.of("name", collectionName));
        //Gauge.builder("ocean.cache.estimated.size", cache, Cache::estimatedSize).tags("name", collectionName)
        //        .description("the approximate number of entries in this cache").register(registry);
    }
}
