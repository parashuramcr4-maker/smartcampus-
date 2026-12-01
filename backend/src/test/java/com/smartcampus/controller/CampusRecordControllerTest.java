package com.smartcampus.controller;

import com.smartcampus.model.CampusModule;
import com.smartcampus.model.CampusRecord;
import com.smartcampus.repository.AuthRepository;
import com.smartcampus.service.CampusRecordService;
import com.smartcampus.util.AccessTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CampusRecordController.class)
@AutoConfigureMockMvc(addFilters = false)
class CampusRecordControllerTest {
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
    void searchesRecords() throws Exception {
        when(recordService.list("courses", "CS")).thenReturn(List.of(course()));

        mockMvc.perform(get("/api/courses").param("search", "CS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("CS 101"));
    }

    @Test
    void getsRecordById() throws Exception {
        when(recordService.get("courses", "course-1")).thenReturn(course());

        mockMvc.perform(get("/api/courses/course-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("course-1"));
    }

    @Test
    void createsRecord() throws Exception {
        when(recordService.create(eq("courses"), anyMap())).thenReturn(course());

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"CS 101","name":"Foundations of Computing",
                                 "department":"Computer Science","instructor":"Jamie Rivera",
                                 "credits":3,"enrolled":20}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value("course-1"));
    }

    @Test
    void updatesRecord() throws Exception {
        when(recordService.update(eq("courses"), eq("course-1"), anyMap())).thenReturn(course());

        mockMvc.perform(put("/api/courses/course-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"CS 101","name":"Foundations of Computing",
                                 "department":"Computer Science","instructor":"Jamie Rivera",
                                 "credits":3,"enrolled":21}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("CS 101"));
    }

    @Test
    void deletesRecord() throws Exception {
        mockMvc.perform(delete("/api/courses/course-1"))
                .andExpect(status().isNoContent());

        verify(recordService).delete("courses", "course-1");
    }

    @Test
    void mapsInvalidRecordInputToBadRequest() throws Exception {
        when(recordService.create(eq("courses"), anyMap()))
                .thenThrow(new IllegalArgumentException("code is required"));

        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("code is required"));
    }

    private CampusRecord course() {
        return new CampusRecord("course-1", CampusModule.COURSES,
                Map.of("code", "CS 101", "name", "Foundations of Computing",
                        "department", "Computer Science", "instructor", "Jamie Rivera",
                        "credits", 3, "enrolled", 20),
                NOW, NOW);
    }
}
