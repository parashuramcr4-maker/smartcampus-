package com.smartcampus.controller;

import com.smartcampus.repository.AuthRepository;
import com.smartcampus.service.CampusInsightsService;
import com.smartcampus.util.AccessTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InsightsController.class)
@AutoConfigureMockMvc(addFilters = false)
class InsightsControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CampusInsightsService insightsService;

    @MockitoBean
    private AuthRepository authRepository;

    @MockitoBean
    private AccessTokenService accessTokenService;

    @Test
    void returnsDashboardStatistics() throws Exception {
        when(insightsService.dashboard()).thenReturn(Map.of("students", 18));

        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students").value(18));
    }

    @Test
    void returnsReportForRequestedPeriod() throws Exception {
        when(insightsService.report("semester")).thenReturn(Map.of("period", "semester"));

        mockMvc.perform(get("/api/reports").param("period", "semester"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("semester"));

        verify(insightsService).report("semester");
    }
}
