package sothoth.ocean.metrics;

import com.github.benmanes.caffeine.cache.Cache;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.cache.CaffeineCacheMetrics;

public class OceanMeterManger
{
    private static OceanMeterProvider PROVIDER = () -> null;

    public static void setProvider(OceanMeterProvider oceanMeterProvider)
    {
        PROVIDER = oceanMeterProvider;
    }

    public static MeterRegistry meterRegistry()
    {
        return PROVIDER.getInstance();
    }

    public static void registerTableCache(String collectionName, Cache<?, ?> cache)
    {
        MeterRegistry registry = meterRegistry();
        if (registry == null)
        {
            return;
        }
        CaffeineCacheMetrics.monitor(registry, cache, collectionName);
    }
}
