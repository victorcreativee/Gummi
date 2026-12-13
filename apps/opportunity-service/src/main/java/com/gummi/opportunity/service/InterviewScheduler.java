package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.InterviewRequests;
import com.gummi.opportunity.model.Application;
import com.gummi.opportunity.model.ApplicationStatus;
import com.gummi.opportunity.model.Opportunity;
import com.gummi.opportunity.repository.ApplicationRepository;
import com.gummi.opportunity.repository.OpportunityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Setting up an interview with someone on the shortlist: the poster offers up to three times, the
 * applicant picks one or asks for others. Times are shown in Kigali time in notifications.
 */
@Service
@org.springframework.scheduling.annotation.EnableScheduling
public class InterviewScheduler {

    static final ZoneId KIGALI = ZoneId.of("Africa/Kigali");
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.ENGLISH);

    private final ApplicationRepository applications;
    private final OpportunityRepository opportunities;
    private final Notifier notifier;
    private final Clock clock;

    @Autowired
    public InterviewScheduler(ApplicationRepository applications, OpportunityRepository opportunities, Notifier notifier) {
        this(applications, opportunities, notifier, Clock.systemUTC());
    }

    InterviewScheduler(ApplicationRepository applications, OpportunityRepository opportunities, Notifier notifier, Clock clock) {
        this.applications = applications;
        this.opportunities = opportunities;
        this.notifier = notifier;
        this.clock = clock;
    }

    @Transactional
    public Application propose(UUID applicationId, InterviewRequests.Propose request) {
        Application application = find(applicationId);
        Opportunity opportunity = opportunityOf(application);
        if (!opportunity.getPosterId().equals(request.actorId())) {
            throw new NotAllowedException("Only the person who posted this can do that.");
        }
        if (application.getStatus() != ApplicationStatus.SHORTLISTED) {
            throw new NotAllowedException("Shortlist someone before setting up an interview.");
        }
        Instant now = clock.instant();
        List<Instant> times = new ArrayList<>();
        for (Instant t : request.times()) {
            if (t == null) throw new BadRequestException("One of the times is missing.");
            Instant minute = t.truncatedTo(ChronoUnit.MINUTES);
            if (!minute.isAfter(now.plus(1, ChronoUnit.HOURS))) {
                throw new BadRequestException("Pick times at least an hour from now.");
            }
            if (minute.isAfter(now.plus(60, ChronoUnit.DAYS))) {
                throw new BadRequestException("Pick times within the next 60 days.");
            }
            if (times.contains(minute)) throw new BadRequestException("Each time should be different.");
            times.add(minute);
        }
        times.sort(null);
        boolean again = application.getInterviewAt() != null || !application.getInterviewOptions().isEmpty()
                || application.getInterviewAskedOther() != null;
        application.proposeInterview(times, request.where());
        notifier.send(application.getApplicantId(), opportunity.getPosterName()
                + (again ? " offered new interview times for " : " would like to interview you for ")
                + "“" + opportunity.getTitle() + "”. Pick a time that works.", link(opportunity));
        return applications.save(application);
    }

    /** With a time: take it. Without: none of them work, so ask for others. */
    @Transactional
    public Application reply(UUID applicationId, InterviewRequests.Reply request) {
        Application application = find(applicationId);
        if (!application.getApplicantId().equals(request.actorId())) {
            throw new NotAllowedException("This isn't your application.");
        }
        if (application.getStatus() != ApplicationStatus.SHORTLISTED) {
            throw new NotAllowedException("This interview is no longer open.");
        }
        List<Instant> options = application.getInterviewOptions();
        if (options.isEmpty()) {
            throw new NotAllowedException("There are no interview times to answer right now.");
        }
        Opportunity opportunity = opportunityOf(application);
        if (request.time() == null) {
            application.askOtherInterviewTimes(request.note());
            notifier.send(opportunity.getPosterId(), application.getApplicantName()
                    + " can't make the interview times for “" + opportunity.getTitle() + "” and asked for others.", link(opportunity));
            return applications.save(application);
        }
        Instant time = request.time().truncatedTo(ChronoUnit.MINUTES);
        if (!options.contains(time)) {
            throw new BadRequestException("Pick one of the times offered.");
        }
        if (!time.isAfter(clock.instant())) {
            throw new BadRequestException("That time has passed. Ask for other times.");
        }
        application.pickInterview(time);
        notifier.send(opportunity.getPosterId(), application.getApplicantName() + " will interview for “"
                + opportunity.getTitle() + "” on " + kigali(time) + ".", link(opportunity));
        return applications.save(application);
    }

    /** Every 15 minutes: anyone with an interview in the next day hears about it once, on both sides. */
    @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 15 * 60 * 1000, initialDelay = 60 * 1000)
    @Transactional
    public int remind() {
        Instant now = clock.instant();
        int sent = 0;
        for (Application a : applications.findByStatusAndInterviewAtBetweenAndInterviewRemindedAtIsNull(
                ApplicationStatus.SHORTLISTED, now, now.plus(24, ChronoUnit.HOURS))) {
            Opportunity opportunity = opportunities.findById(a.getOpportunityId()).orElse(null);
            a.markInterviewReminded(now);
            applications.save(a);
            if (opportunity == null || opportunity.isClosed()) continue;
            String when = kigali(a.getInterviewAt());
            notifier.send(a.getApplicantId(), "Reminder: your interview for “" + opportunity.getTitle() + "” is "
                    + when + ", " + a.getInterviewWhere() + ".", link(opportunity));
            notifier.send(opportunity.getPosterId(), "Reminder: you're interviewing " + a.getApplicantName() + " for “"
                    + opportunity.getTitle() + "” " + when + ".", link(opportunity));
            sent++;
        }
        return sent;
    }

    static String kigali(Instant time) {
        return WHEN.format(time.atZone(KIGALI)) + " Kigali time";
    }

    private Application find(UUID id) {
        return applications.findById(id).orElseThrow(() -> new NotFoundException("We couldn't find that application."));
    }

    private Opportunity opportunityOf(Application application) {
        return opportunities.findById(application.getOpportunityId())
                .orElseThrow(() -> new NotFoundException("We couldn't find that opportunity."));
    }

    private static String link(Opportunity opportunity) {
        return "/opportunities/" + opportunity.getId();
    }
}
