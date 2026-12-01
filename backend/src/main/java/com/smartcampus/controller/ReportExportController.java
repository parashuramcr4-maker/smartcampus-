package com.smartcampus.controller;

import com.smartcampus.dto.ReportExportStatus;
import com.smartcampus.service.ReportExportService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;

@RestController
@RequestMapping("/api/reports/exports")
public class ReportExportController {
    private final ReportExportService exportService;

    public ReportExportController(ReportExportService exportService) {
        this.exportService = exportService;
    }

    @PostMapping
    public ResponseEntity<ReportExportStatus> submit(
            @RequestParam(required = false, defaultValue = "month") String period) {
        return ResponseEntity.accepted().body(exportService.submit(period));
    }

    @GetMapping("/{id}")
    public ReportExportStatus status(@PathVariable String id) {
        return exportService.getStatus(id);
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> download(@PathVariable String id) {
        Path file = exportService.getCompletedFile(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("campus-report-" + id + ".json").build().toString())
                .body(new FileSystemResource(file));
    }
}
