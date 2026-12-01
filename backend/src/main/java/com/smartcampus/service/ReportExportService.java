package com.smartcampus.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcampus.dto.ReportExportStatus;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ReportExportService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ReportExportService.class);
    private static final Set<String> ALLOWED_PERIODS = Set.of("week", "month", "semester", "year");

    private final CampusInsightsService insightsService;
    private final ObjectMapper objectMapper;
    private final TaskExecutor executor;
    private final Path exportDirectory;
    // ConcurrentHashMap safely publishes immutable job snapshots between API and worker threads.
    private final ConcurrentHashMap<UUID, ReportExportStatus> jobs = new ConcurrentHashMap<>();

    public ReportExportService(CampusInsightsService insightsService, ObjectMapper objectMapper,
                              @Qualifier("reportExportExecutor") TaskExecutor executor,
                              @Value("${app.report.export-dir:${java.io.tmpdir}/smart-campus-report-exports}")
                              String exportDirectory) {
        this.insightsService = insightsService;
        this.objectMapper = objectMapper;
        this.executor = executor;
        this.exportDirectory = Path.of(exportDirectory).toAbsolutePath().normalize();
    }

    public ReportExportStatus submit(String period) {
        String normalizedPeriod = period == null ? "month" : period.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_PERIODS.contains(normalizedPeriod)) {
            throw new IllegalArgumentException("period must be week, month, semester, or year");
        }

        UUID jobId = UUID.randomUUID();
        ReportExportStatus queued = status(jobId, "QUEUED", null);
        jobs.put(jobId, queued);
        try {
            // Runnable is a functional interface; TaskExecutor runs this work on a managed worker thread.
            executor.execute(() -> generate(jobId, normalizedPeriod));
        } catch (TaskRejectedException exception) {
            jobs.remove(jobId);
            throw new ConflictException("The report export queue is full; try again shortly");
        }
        return queued;
    }

    public ReportExportStatus getStatus(String id) {
        UUID jobId = parseId(id);
        ReportExportStatus status = jobs.get(jobId);
        if (status == null) {
            throw new ResourceNotFoundException("Report export was not found");
        }
        return status;
    }

    public Path getCompletedFile(String id) {
        UUID jobId = parseId(id);
        ReportExportStatus status = getStatus(jobId.toString());
        if (!"COMPLETED".equals(status.status())) {
            String message = "FAILED".equals(status.status())
                    ? status.error() : "Report export is not ready";
            throw new ConflictException(message);
        }
        Path file = exportDirectory.resolve(jobId + ".json").normalize();
        if (!file.startsWith(exportDirectory) || !Files.isRegularFile(file)) {
            throw new ResourceNotFoundException("Report export file was not found");
        }
        return file;
    }

    private void generate(UUID jobId, String period) {
        jobs.computeIfPresent(jobId, (id, current) -> status(id, "RUNNING", null));
        try {
            Map<String, Object> report = insightsService.report(period);
            Files.createDirectories(exportDirectory);
            Path file = exportDirectory.resolve(jobId + ".json");
            Files.writeString(file, objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(report),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            jobs.computeIfPresent(jobId, (id, current) -> status(id, "COMPLETED", null));
        } catch (IOException exception) {
            markFailed(jobId, exception);
        } catch (RuntimeException exception) {
            markFailed(jobId, exception);
        }
    }

    private void markFailed(UUID jobId, Exception exception) {
        LOGGER.error("Report export {} failed", jobId, exception);
        jobs.computeIfPresent(jobId,
                (id, current) -> status(id, "FAILED", "Report export failed; please retry"));
    }

    private ReportExportStatus status(UUID jobId, String state, String error) {
        return new ReportExportStatus(jobId.toString(), state,
                "/api/reports/exports/" + jobId + "/file", error);
    }

    private UUID parseId(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Report export ID must be a UUID");
        }
    }
}
