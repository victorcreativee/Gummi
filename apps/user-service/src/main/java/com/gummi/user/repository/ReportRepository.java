package com.gummi.user.repository;

import com.gummi.user.model.Report;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReportRepository extends JpaRepository<Report, UUID> {

    List<Report> findByStatusOrderByCreatedAtAsc(Report.Status status);

    List<Report> findTop50ByStatusNotOrderByResolvedAtDesc(Report.Status status);

    boolean existsByTargetIdAndReporterIdAndStatus(UUID targetId, UUID reporterId, Report.Status status);

    List<Report> findByTargetIdAndStatus(UUID targetId, Report.Status status);
}
