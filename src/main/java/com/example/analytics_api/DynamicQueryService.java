package com.example.analytics_api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.sql.*;
import java.time.Duration;
import java.util.*;

@Service
public class DynamicQueryService {

    private final StringRedisTemplate redisTemplate;
    private final MetricsService metricsService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public DynamicQueryService(
            StringRedisTemplate redisTemplate,
            MetricsService metricsService) {

        this.redisTemplate = redisTemplate;
        this.metricsService = metricsService;
    }

    private String generateKey(String query)
            throws Exception {

        MessageDigest md = MessageDigest.getInstance("MD5");

        byte[] hash = md.digest(query.getBytes());

        StringBuilder sb = new StringBuilder();

        for (byte b : hash) {

            sb.append(
                    String.format("%02x", b));
        }

        return "sqlcache:" + sb;
    }

    public List<Map<String, Object>> executeQuery(
            String sql) throws Exception {

        metricsService.incrementTotalQueries();

        sql = sql.trim();

        long start = System.currentTimeMillis();

        System.out.println(
                "[QUERY RECEIVED] " + sql);

        if (!sql.toUpperCase().startsWith("SELECT")) {

            metricsService.incrementBlockedQueries();

            System.out.println(
                    "[SECURITY] Blocked query: "
                            + sql);

            throw new RuntimeException(
                    "Only SELECT queries are allowed.");
        }

        String cacheKey = generateKey(sql);

        String cachedJson = redisTemplate.opsForValue()
                .get(cacheKey);

        if (cachedJson != null) {

            metricsService.incrementCacheHits();

            System.out.println(
                    "FROM REDIS CACHE");

            long end = System.currentTimeMillis();

            System.out.println(
                    "Execution Time = "
                            + (end - start)
                            + " ms");

            return objectMapper.readValue(
                    cachedJson,
                    new TypeReference<List<Map<String, Object>>>() {
                    });
        }

        metricsService.incrementCacheMisses();

        System.out.println(
                "CACHE MISS -> POSTGRESQL");

        List<Map<String, Object>> result = new ArrayList<>();

        Connection conn = DriverManager.getConnection(
                "jdbc:postgresql://localhost:5432/analyzer_db",
                "postgres",
                "@Postgresql123");

        Statement stmt = conn.createStatement();

        ResultSet rs = stmt.executeQuery(sql);

        ResultSetMetaData meta = rs.getMetaData();

        int cols = meta.getColumnCount();

        while (rs.next()) {

            Map<String, Object> row = new HashMap<>();

            for (int i = 1; i <= cols; i++) {

                row.put(
                        meta.getColumnName(i),
                        rs.getObject(i));
            }

            result.add(row);
        }

        conn.close();

        String jsonResult = objectMapper.writeValueAsString(
                result);

        redisTemplate.opsForValue()
                .set(
                        cacheKey,
                        jsonResult,
                        Duration.ofMinutes(5));

        long end = System.currentTimeMillis();

        System.out.println(
                "Execution Time = "
                        + (end - start)
                        + " ms");
        System.out.println("RESULT = " + result);
        return result;
    }
}