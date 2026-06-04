package com.example.analytics_api;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

@Service
public class MetricsService {

    private final Counter totalQueries;
    private final Counter cacheHits;
    private final Counter cacheMisses;
    private final Counter blockedQueries;

    public MetricsService(MeterRegistry registry) {

        totalQueries = Counter.builder("total_queries")
                .description("Total Queries")
                .register(registry);

        cacheHits = Counter.builder("cache_hits")
                .description("Cache Hits")
                .register(registry);

        cacheMisses = Counter.builder("cache_misses")
                .description("Cache Misses")
                .register(registry);

        blockedQueries = Counter.builder("blocked_queries")
                .description("Blocked Queries")
                .register(registry);
    }

    public void incrementTotalQueries() {
        totalQueries.increment();
    }

    public void incrementCacheHits() {
        cacheHits.increment();
    }

    public void incrementCacheMisses() {
        cacheMisses.increment();
    }

    public void incrementBlockedQueries() {
        blockedQueries.increment();
    }

    public double getTotalQueries() {
        return totalQueries.count();
    }

    public double getCacheHits() {
        return cacheHits.count();
    }

    public double getCacheMisses() {
        return cacheMisses.count();
    }

    public double getBlockedQueries() {
        return blockedQueries.count();
    }
}