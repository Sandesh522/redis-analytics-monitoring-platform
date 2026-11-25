package com.example.analytics_api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {
    private static final Duration TTL = Duration.ofMinutes(5);
    private static final TypeReference<List<Map<String, Object>>> ROWS = new TypeReference<>() {};
    private final JdbcTemplate database;
    private final StringRedisTemplate redis;
    private final MetricsService metrics;
    private final ObjectMapper json;

    public AnalyticsService(JdbcTemplate database, StringRedisTemplate redis, MetricsService metrics, ObjectMapper json) {
        this.database = database;
        this.redis = redis;
        this.metrics = metrics;
        this.json = json;
    }

    public record Result(String report, String label, String sql, String cache, double elapsedMs,
                         List<Map<String, Object>> rows) {}

    public Result run(Report report) {
        long start = System.nanoTime();
        String key = cacheKey(report);
        String cached = redis.opsForValue().get(key);
        List<Map<String, Object>> rows;
        try {
            if (cached == null) {
                rows = database.queryForList(report.sql);
                redis.opsForValue().set(key, json.writeValueAsString(rows), TTL);
            } else {
                rows = json.readValue(cached, ROWS);
            }
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not encode or decode cached report", e);
        }
        long elapsed = System.nanoTime() - start;
        metrics.record(cached != null, elapsed);
        return new Result(report.id, report.label, report.sql, cached == null ? "MISS" : "HIT", elapsed / 1_000_000.0, rows);
    }

    public void clear() {
        redis.delete(Arrays.stream(Report.values()).map(this::cacheKey).toList());
    }

    private String cacheKey(Report report) {
        return "redis-analytics:reports:v1:" + report.id;
    }
}
