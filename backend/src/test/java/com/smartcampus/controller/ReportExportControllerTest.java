package com.smartcampus.controller;

import com.smartcampus.dto.ReportExportStatus;
import com.smartcampus.repository.AuthRepository;
import com.smartcampus.service.ReportExportService;
import com.smartcampus.util.AccessTokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReportExportController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReportExportControllerTest {
    private static final String EXPORT_ID = "ab2a5120-8868-4ed8-b68a-a9be28f994c2";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportExportService exportService;

    @MockitoBean
    private AuthRepository authRepository;

    @MockitoBean
    private AccessTokenService accessTokenService;

    @TempDir
    private Path tempDirectory;

    @Test
    void queuesAnExportAndReturnsAccepted() throws Exception {
        when(exportService.submit("month"))
                .thenReturn(new ReportExportStatus(EXPORT_ID, "QUEUED",
                        "/api/reports/exports/" + EXPORT_ID + "/file", null));

        mockMvc.perform(post("/api/reports/exports").param("period", "month"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value(EXPORT_ID))
                .andExpect(jsonPath("$.status").value("QUEUED"));
    }

    @Test
    void returnsExportStatus() throws Exception {
        when(exportService.getStatus(EXPORT_ID))
                .thenReturn(new ReportExportStatus(EXPORT_ID, "COMPLETED",
                        "/api/reports/exports/" + EXPORT_ID + "/file", null));

        mockMvc.perform(get("/api/reports/exports/" + EXPORT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void downloadsCompletedReportFile() throws Exception {
        Path file = tempDirectory.resolve("report.json");
        Files.writeString(file, "{\"period\":\"month\"}");
        when(exportService.getCompletedFile(EXPORT_ID)).thenReturn(file);

        mockMvc.perform(get("/api/reports/exports/" + EXPORT_ID + "/file"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString(EXPORT_ID + ".json")))
                .andExpect(content().string("{\"period\":\"month\"}"));
    }
}
