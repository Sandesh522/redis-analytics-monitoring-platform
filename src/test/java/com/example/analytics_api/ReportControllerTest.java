package com.example.analytics_api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(properties = "analytics.allow-cache-clear=false", controllers = ReportController.class)
class ReportControllerTest {
    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private AnalyticsService analytics;
    @MockitoBean
    private MetricsService metrics;

    @Test
    void publicSettingsDisableCacheEviction() throws Exception {
        mvc.perform(post("/cache/clear")).andExpect(status().isForbidden());
        verifyNoInteractions(analytics);
    }

    @Test
    void unsupportedSqlIsCountedWithoutRunningAReport() throws Exception {
        mvc.perform(post("/analytics/query").contentType(MediaType.APPLICATION_JSON)
                .content("{\"query\":\"SELECT 1\"}")).andExpect(status().isBadRequest());
        verify(metrics).reject();
        verifyNoInteractions(analytics);
    }
}
