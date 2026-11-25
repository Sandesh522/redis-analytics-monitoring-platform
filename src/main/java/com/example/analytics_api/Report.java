package com.example.analytics_api;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

enum Report {
    CUSTOMER_COUNT("customer-count", "Customer count", "SELECT COUNT(*) AS count FROM customers"),
    TOP_STATES("top-states", "Top five states",
            "SELECT customer_state AS state, COUNT(*) AS count FROM customers " +
            "GROUP BY customer_state ORDER BY count DESC, state LIMIT 5"),
    DISTRIBUTION("state-distribution", "State distribution",
            "SELECT customer_state AS state, COUNT(*) AS count FROM customers " +
            "GROUP BY customer_state ORDER BY count DESC, state");

    final String id;
    final String label;
    final String sql;

    Report(String id, String label, String sql) {
        this.id = id;
        this.label = label;
        this.sql = sql;
    }

    static Optional<Report> fromSql(String sql) {
        if (sql == null || sql.length() > 1000) return Optional.empty();
        String normalized = sql.strip().replaceFirst(";$", "").strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        if (normalized.equals("select count(*) from customers")) return Optional.of(CUSTOMER_COUNT);
        return Arrays.stream(values()).filter(report -> report.sql.toLowerCase(Locale.ROOT).equals(normalized)).findFirst();
    }
}
