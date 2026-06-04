package com.example.analytics_api;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
public class AnalyticsService {

    @Cacheable("stateDistribution")
    public List<Map<String, Object>> getStateDistribution() {

        System.out.println("RUNNING ANALYTICS QUERY...");

        List<Map<String, Object>> result = new ArrayList<>();

        try {

            Connection conn = DriverManager.getConnection(
                    "jdbc:postgresql://localhost:5432/analyzer_db",
                    "postgres",
                    "@Postgresql123");

            Statement stmt = conn.createStatement();

            ResultSet rs = stmt.executeQuery(
                    "SELECT customer_state, COUNT(*) AS total " +
                            "FROM customers " +
                            "GROUP BY customer_state " +
                            "ORDER BY total DESC");

            while (rs.next()) {

                Map<String, Object> row = new HashMap<>();

                row.put("state", rs.getString("customer_state"));
                row.put("count", rs.getInt("total"));

                result.add(row);
            }

            conn.close();

        } catch (Exception e) {

            throw new RuntimeException(e);
        }

        return result;
    }
    @Cacheable("topStates")
public List<Map<String, Object>> getTopStates() {

    System.out.println("RUNNING TOP STATES QUERY...");

    List<Map<String, Object>> result = new ArrayList<>();

    try {

        Connection conn = DriverManager.getConnection(
                "jdbc:postgresql://localhost:5432/analyzer_db",
                "postgres",
                "@Postgresql123"
        );

        Statement stmt = conn.createStatement();

        ResultSet rs = stmt.executeQuery(
                "SELECT customer_state, COUNT(*) AS total " +
                "FROM customers " +
                "GROUP BY customer_state " +
                "ORDER BY total DESC " +
                "LIMIT 5"
        );

        while (rs.next()) {

            Map<String, Object> row = new HashMap<>();

            row.put("state", rs.getString("customer_state"));
            row.put("count", rs.getInt("total"));

            result.add(row);
        }

        conn.close();

    } catch (Exception e) {

        throw new RuntimeException(e);
    }

    return result;
}
}