package com.gummi.user.service;

import com.gummi.user.dto.ReportRequest;
import com.gummi.user.model.Report;
import com.gummi.user.repository.ReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReportServiceTest {

    private final UUID reporter = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID proof = UUID.randomUUID();

    private ReportRepository reports;
    private ReportService service;

    @BeforeEach
    void setUp() {
        reports = mock(ReportRepository.class);
        service = new ReportService(reports);
        when(reports.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    private ReportRequest report(UUID who) {
        return new ReportRequest(who, "Aline", "MEMBER", Report.Target.PROOF, proof, owner, "A dashboard",
                Report.Reason.COPIED, "Same as a Dribbble shot.", null);
    }

    @Test
    void anyoneCanReportSomeoneElsesWork() {
        assertEquals(Report.Status.OPEN, service.report(report(reporter)).getStatus());
    }

    @Test
    void nobodyReportsTheirOwnWork() {
        assertThrows(IllegalArgumentException.class, () -> service.report(report(owner)));
    }

    @Test
    void oneOpenReportPerPersonPerThing() {
        when(reports.existsByTargetIdAndReporterIdAndStatus(proof, reporter, Report.Status.OPEN)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.report(report(reporter)));
    }

    @Test
    void settlingOneReportSettlesEveryOpenReportAboutIt() {
        Report first = service.report(report(reporter));
        Report second = service.report(report(UUID.randomUUID()));
        UUID id = UUID.randomUUID();
        when(reports.findById(id)).thenReturn(Optional.of(first));
        when(reports.findByTargetIdAndStatus(proof, Report.Status.OPEN)).thenReturn(List.of(first, second));
        when(reports.saveAll(any())).thenAnswer(call -> call.getArgument(0));

        service.resolve(id, Report.Status.ACTED, "Proof removed");

        assertEquals(Report.Status.ACTED, first.getStatus());
        assertEquals(Report.Status.ACTED, second.getStatus());
    }
}
