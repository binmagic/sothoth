package sothoth.ocean.metrics;

import io.micrometer.core.instrument.MeterRegistry;

public interface OceanMeterProvider
{
    MeterRegistry getInstance();
}
