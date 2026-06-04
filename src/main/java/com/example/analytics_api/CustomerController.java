package com.example.analytics_api;

import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class CustomerController {

    private final CustomerService customerService;
    private final AnalyticsService analyticsService;
    private final DynamicQueryService dynamicQueryService;
    private final MetricsService metricsService;

    public CustomerController(
            CustomerService customerService,
            AnalyticsService analyticsService,
            DynamicQueryService dynamicQueryService,
            MetricsService metricsService) {

        this.customerService = customerService;
        this.analyticsService = analyticsService;
        this.dynamicQueryService = dynamicQueryService;
        this.metricsService = metricsService;
    }

    @GetMapping("/customers/count")
    public String getCustomerCount() {

        return "Customer Count = "
                + customerService.getCustomerCount();
    }

    @GetMapping("/cache/clear")
    public String clearCache() {

        customerService.clearCustomerCache();

        return "Cache Cleared";
    }

    @GetMapping("/analytics/state-distribution")
    public Object stateDistribution() {

        return analyticsService.getStateDistribution();
    }

    @GetMapping("/analytics/top-5-states")
    public Object topStates() {

        return analyticsService.getTopStates();
    }

    @PostMapping("/analytics/query")
    public Object runQuery(
            @RequestBody QueryRequest request) {

        try {

            return dynamicQueryService.executeQuery(
                    request.getQuery());

        } catch (Exception e) {

            return e.getMessage();
        }
    }

    @GetMapping("/metrics")
    public Map<String, Object> metrics() {

        return Map.of(
                "totalQueries",
                metricsService.getTotalQueries(),

                "cacheHits",
                metricsService.getCacheHits(),

                "cacheMisses",
                metricsService.getCacheMisses(),

                "blockedQueries",
                metricsService.getBlockedQueries());
    }
}