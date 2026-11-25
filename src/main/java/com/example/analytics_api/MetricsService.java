package com.example.analytics_api;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class MetricsService {
    private final Timer hits;
    private final Timer misses;
    private final Counter blocked;

    public MetricsService(MeterRegistry registry) {
        hits = registry.timer("analytics.report.duration", "cache", "hit");
        misses = registry.timer("analytics.report.duration", "cache", "miss");
        blocked = registry.counter("analytics.report.blocked");
    }

    public void record(boolean hit, long nanos) {
        (hit ? hits : misses).record(nanos, TimeUnit.NANOSECONDS);
    }

    public void reject() {
        blocked.increment();
    }

    public Map<String, Object> snapshot() {
        long cacheHits = hits.count();
        long cacheMisses = misses.count();
        long rejected = (long) blocked.count();
        return Map.of("totalQueries", cacheHits + cacheMisses + rejected, "cacheHits", cacheHits,
                "cacheMisses", cacheMisses, "blockedQueries", rejected);
    }
}
