package com.smartcampus.controller;

import com.smartcampus.config.BearerTokenFilter;
import com.smartcampus.model.CampusModule;
import com.smartcampus.model.CampusRecord;
import com.smartcampus.repository.AuthRepository;
import com.smartcampus.service.CampusRecordService;
import com.smartcampus.util.AccessTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EventRegistrationController.class)
@AutoConfigureMockMvc(addFilters = false)
class EventRegistrationControllerTest {
    private static final String USER_ID = "00000000-0000-4000-8000-000000000001";
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CampusRecordService recordService;

    @MockitoBean
    private AuthRepository authRepository;

    @MockitoBean
    private AccessTokenService accessTokenService;

    @Test
    void registersAuthenticatedUserForAnEvent() throws Exception {
        CampusRecord event = new CampusRecord("event-1", CampusModule.EVENTS,
                Map.of("name", "Campus Showcase", "attendees", 25), NOW, NOW);
        when(recordService.registerForEvent("event-1", USER_ID)).thenReturn(event);

        mockMvc.perform(post("/api/events/event-1/register")
                        .requestAttr(BearerTokenFilter.AUTHENTICATED_USER_ID, USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("event-1"))
                .andExpect(jsonPath("$.attendees").value(25));

        verify(recordService).registerForEvent("event-1", USER_ID);
    }
}
