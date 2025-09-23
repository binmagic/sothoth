package sothoth.ocean.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class OceanMeterManger
{
    private static OceanMeterProvider PROVIDER = () -> null;

    private static Map<String, Map<String, Counter>> COUNTER_MAP = new ConcurrentHashMap<>();

    public static void setProvider(OceanMeterProvider oceanMeterProvider)
    {
        PROVIDER = oceanMeterProvider;
    }

    public static MeterRegistry meterRegistry()
    {
        return PROVIDER.getInstance();
    }

    /**
     * 打点
     */
    public static void metric(String type, String collectionName)
    {
        MeterRegistry registry = meterRegistry();
        if (registry == null)
        {
            return;
        }
        Map<String, Counter> innerMap = COUNTER_MAP.computeIfAbsent(type, k -> new ConcurrentHashMap<>());
        innerMap.computeIfAbsent(collectionName, k -> registry.counter("mongo", List.of(Tag.of("type", type), Tag.of("collection", collectionName))))
                .increment();
    }
}
