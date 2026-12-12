package com.gummi.user.service;

import com.gummi.user.dto.ReportRequest;
import com.gummi.user.model.Report;
import com.gummi.user.repository.ReportRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ReportService {

    private final ReportRepository reports;

    public ReportService(ReportRepository reports) {
        this.reports = reports;
    }

    public Report report(ReportRequest request) {
        if (request.actorId().equals(request.targetOwnerId()) || request.actorId().equals(request.targetId())) {
            throw new IllegalArgumentException("You can't report your own work.");
        }
        if (reports.existsByTargetIdAndReporterIdAndStatus(request.targetId(), request.actorId(), Report.Status.OPEN)) {
            throw new IllegalArgumentException("You've already reported this. Gummi will look at it.");
        }
        String note = request.note() == null || request.note().isBlank() ? null : request.note().trim();
        String name = request.actorName() == null || request.actorName().isBlank() ? "Gummi member" : request.actorName().trim();
        Report report = new Report(request.targetType(), request.targetId(), request.targetOwnerId(),
                request.targetTitle().trim(), request.reason(), note, request.actorId(), name);
        // Only paths on Gummi itself, so a report can never send the admin somewhere else.
        if (request.targetLink() != null && request.targetLink().matches("/[A-Za-z0-9/_#?=&-]*")) report.linkTo(request.targetLink());
        return reports.save(report);
    }

    /** Open reports first, oldest first, then the most recently settled. */
    public List<Report> forAdmin() {
        List<Report> all = new ArrayList<>(reports.findByStatusOrderByCreatedAtAsc(Report.Status.OPEN));
        all.addAll(reports.findTop50ByStatusNotOrderByResolvedAtDesc(Report.Status.OPEN));
        return all;
    }

    /** Settling one report settles every open report about the same thing. */
    public List<Report> resolve(UUID reportId, Report.Status status, String resolution) {
        if (status == null || status == Report.Status.OPEN) {
            throw new IllegalArgumentException("Choose how the report was settled.");
        }
        Report report = reports.findById(reportId).orElseThrow(() -> new IllegalArgumentException("We couldn't find that report."));
        List<Report> same = reports.findByTargetIdAndStatus(report.getTargetId(), Report.Status.OPEN);
        same.forEach(r -> r.resolve(status, resolution == null || resolution.isBlank() ? null : resolution.trim()));
        return reports.saveAll(same);
    }
}
