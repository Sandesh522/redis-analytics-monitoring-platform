package com.example.analytics_api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
public class ReportController {
    private final AnalyticsService analytics;
    private final MetricsService metrics;
    private final boolean allowCacheClear;

    public ReportController(AnalyticsService analytics, MetricsService metrics,
                            @Value("${analytics.allow-cache-clear}") boolean allowCacheClear) {
        this.analytics = analytics;
        this.metrics = metrics;
        this.allowCacheClear = allowCacheClear;
    }

    @GetMapping("/api/reports")
    public List<Map<String, String>> reports() {
        return Arrays.stream(Report.values())
                .map(r -> Map.of("id", r.id, "label", r.label, "sql", r.sql)).toList();
    }

    @GetMapping("/api/settings")
    public Map<String, Boolean> settings() {
        return Map.of("allowCacheClear", allowCacheClear);
    }

    @GetMapping("/api/reports/{id}")
    public AnalyticsService.Result report(@PathVariable String id) {
        Report report = Arrays.stream(Report.values()).filter(r -> r.id.equals(id)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return analytics.run(report);
    }

    @GetMapping("/customers/count")
    public String count() {
        return "Customer Count = " + analytics.run(Report.CUSTOMER_COUNT).rows().get(0).get("count");
    }

    @GetMapping("/analytics/state-distribution")
    public Object distribution() {
        return analytics.run(Report.DISTRIBUTION).rows();
    }

    @GetMapping("/analytics/top-5-states")
    public Object topStates() {
        return analytics.run(Report.TOP_STATES).rows();
    }

    @PostMapping("/analytics/query")
    public Object query(@RequestBody QueryRequest request) {
        Report report = Report.fromSql(request.query()).orElseThrow(() -> {
            metrics.reject();
            return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a report from /api/reports");
        });
        return analytics.run(report).rows();
    }

    @PostMapping("/cache/clear")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear() {
        if (!allowCacheClear) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        analytics.clear();
    }

    @GetMapping("/metrics")
    public Map<String, Object> metrics() {
        return metrics.snapshot();
    }
}
