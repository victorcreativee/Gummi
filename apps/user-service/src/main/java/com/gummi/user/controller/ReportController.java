package com.gummi.user.controller;

import com.gummi.user.dto.ReportRequest;
import com.gummi.user.model.Report;
import com.gummi.user.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class ReportController {

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @PostMapping("/api/reports")
    public Map<String, Object> report(@Valid @RequestBody ReportRequest request) {
        reports.report(request);
        return Map.of("success", true);
    }

    /** Service to service: only the gateway's admin routes reach these. */
    @PostMapping("/internal/admin/reports")
    public List<Report> forAdmin() {
        return reports.forAdmin();
    }

    @PostMapping("/internal/admin/reports/{reportId}/resolve")
    public List<Report> resolve(@PathVariable UUID reportId, @RequestBody Map<String, String> body) {
        return reports.resolve(reportId, Report.Status.valueOf(body.getOrDefault("status", "OPEN")), body.get("resolution"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
    }
}
