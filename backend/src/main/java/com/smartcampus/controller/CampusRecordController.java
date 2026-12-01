package com.smartcampus.controller;

import com.smartcampus.model.CampusRecord;
import com.smartcampus.service.CampusRecordService;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/{module:courses|classrooms|laboratories|equipment|events|notifications}")
public class CampusRecordController {
    private final CampusRecordService recordService;

    public CampusRecordController(CampusRecordService recordService) {
        this.recordService = recordService;
    }

    @GetMapping
    public List<Map<String, Object>> list(@PathVariable String module,
                                          @RequestParam(required = false) @Size(max = 100) String search) {
        return recordService.list(module, search).stream().map(CampusRecord::toApiResponse).toList();
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable String module, @PathVariable String id) {
        return recordService.get(module, id).toApiResponse();
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@PathVariable String module,
                                                       @RequestBody Map<String, Object> fields) {
        CampusRecord record = recordService.create(module, fields);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/{module}/{id}")
                .buildAndExpand(module, record.getId()).toUri())
                .body(record.toApiResponse());
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable String module, @PathVariable String id,
                                      @RequestBody Map<String, Object> fields) {
        return recordService.update(module, id, fields).toApiResponse();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String module, @PathVariable String id) {
        recordService.delete(module, id);
        return ResponseEntity.noContent().build();
    }
}
