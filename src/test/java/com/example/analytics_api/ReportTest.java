package com.example.analytics_api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReportTest {
    @Test
    void recognizesAllCatalogQueries() {
        for (Report report : Report.values()) {
            assertEquals(report, Report.fromSql(report.sql).orElseThrow());
        }
    }

    @Test
    void preservesCountShorthandAndIgnoresCaseAndWhitespace() {
        assertEquals(Report.CUSTOMER_COUNT, Report.fromSql("  select  COUNT(*)\nfrom customers; ").orElseThrow());
    }

    @Test
    void rejectsStatementsOutsideTheCatalog() {
        assertTrue(Report.fromSql("SELECT 1").isEmpty());
        assertTrue(Report.fromSql(null).isEmpty());
        assertTrue(Report.fromSql(" ".repeat(1001)).isEmpty());
    }
}
