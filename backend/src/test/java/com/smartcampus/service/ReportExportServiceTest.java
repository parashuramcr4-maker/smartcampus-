package com.smartcampus.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcampus.dto.ReportExportStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.task.TaskExecutor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportExportServiceTest {
    @TempDir
    private Path exportDirectory;

    @Test
    void generatesReportOnQueuedWorkerAndWritesJsonFile() throws Exception {
        CampusInsightsService insightsService = mock(CampusInsightsService.class);
        when(insightsService.report("week")).thenReturn(Map.of("period", "week", "totalRecords", 7));
        AtomicReference<Runnable> workerTask = new AtomicReference<>();
        TaskExecutor executor = workerTask::set;
        ReportExportService service = new ReportExportService(
                insightsService, new ObjectMapper(), executor, exportDirectory.toString());

        ReportExportStatus queued = service.submit("week");

        assertEquals("QUEUED", queued.status());
        workerTask.get().run();

        ReportExportStatus completed = service.getStatus(queued.id());
        assertEquals("COMPLETED", completed.status());
        Path file = service.getCompletedFile(queued.id());
        assertTrue(Files.isRegularFile(file));
        String reportJson = Files.readString(file);
        assertTrue(reportJson.contains("\"period\" : \"week\""));
        assertTrue(reportJson.contains("\"totalRecords\" : 7"));
    }

    @Test
    void rejectsUnsupportedReportPeriodsBeforeQueueingWork() {
        TaskExecutor executor = task -> {
            throw new AssertionError("Invalid periods must not be queued");
        };
        ReportExportService service = new ReportExportService(
                mock(CampusInsightsService.class), new ObjectMapper(), executor, exportDirectory.toString());

        assertThrows(IllegalArgumentException.class, () -> service.submit("all-time"));
    }
}
