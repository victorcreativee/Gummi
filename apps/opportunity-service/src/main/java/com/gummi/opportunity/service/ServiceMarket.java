package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.*;
import com.gummi.opportunity.model.*;
import com.gummi.opportunity.repository.RequestMessageRepository;
import com.gummi.opportunity.repository.ServiceOfferRepository;
import com.gummi.opportunity.repository.ServiceRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.gummi.opportunity.model.ServiceRequestStatus.*;

/**
 * Professionals offer their work; anyone signed in can ask for it. A request moves from asked to
 * done in a private thread, and only finished work can be reviewed, so ratings mean something.
 */
@Service
public class ServiceMarket {

    /** Who may move a request on, and to what. */
    private static final Map<ServiceRequestStatus, Set<ServiceRequestStatus>> OWNER_MOVES = Map.of(
            REQUESTED, EnumSet.of(ACCEPTED, DECLINED),
            ACCEPTED, EnumSet.of(DELIVERED)
    );
    private static final Map<ServiceRequestStatus, Set<ServiceRequestStatus>> CLIENT_MOVES = Map.of(
            REQUESTED, EnumSet.of(CANCELLED),
            ACCEPTED, EnumSet.of(CANCELLED),
            DELIVERED, EnumSet.of(COMPLETED)
    );

    private final ServiceOfferRepository services;
    private final ServiceRequestRepository requests;
    private final RequestMessageRepository messages;
    private final TrustClient trust;
    private final Notifier notifier;
    private final PaymentClient payments;

    public ServiceMarket(
            ServiceOfferRepository services,
            ServiceRequestRepository requests,
            RequestMessageRepository messages,
            TrustClient trust,
            Notifier notifier,
            PaymentClient payments
    ) {
        this.services = services;
        this.requests = requests;
        this.messages = messages;
        this.trust = trust;
        this.notifier = notifier;
        this.payments = payments;
    }

    public List<ServiceOffer> list(CareerCategory career, UUID ownerId) {
        List<ServiceOffer> found = ownerId != null ? services.findByOwnerIdOrderByCreatedAtDesc(ownerId)
                : career != null ? services.findByCareerAndActiveTrueOrderByCreatedAtDesc(career)
                : services.findByActiveTrueOrderByCreatedAtDesc();
        found = found.stream().filter(s -> !s.isRemoved()).toList();
        Map<UUID, List<ServiceRequest>> done = requests
                .findByServiceIdInAndStatus(found.stream().map(ServiceOffer::getId).toList(), COMPLETED).stream()
                .collect(Collectors.groupingBy(ServiceRequest::getServiceId));
        found.forEach(s -> withStats(s, done.getOrDefault(s.getId(), List.of())));
        return found;
    }

    public ServiceOffer get(UUID serviceId) {
        ServiceOffer service = services.findById(serviceId)
                .filter(s -> !s.isRemoved())
                .orElseThrow(() -> new NotFoundException("We couldn't find that service."));
        return withStats(service, requests.findByServiceIdAndStatusOrderByUpdatedAtDesc(serviceId, COMPLETED));
    }

    public List<ServiceReview> reviews(UUID serviceId) {
        return requests.findByServiceIdAndStatusOrderByUpdatedAtDesc(serviceId, COMPLETED).stream()
                .filter(r -> r.getRating() != null)
                .map(r -> new ServiceReview(r.getClientName(), r.getRating(), r.getReview(), r.getUpdatedAt()))
                .toList();
    }

    public ServiceOffer create(ServiceInput input) {
        Actor actor = input.actor();
        requireCanOffer(actor, input.career());
        ServiceOffer service = new ServiceOffer(actor.id(), actor.displayName());
        service.describe(input.career(), input.title(), input.summary(), input.includes(), checkedPrice(input), currencyOf(input.currency()), input.deliveryDays());
        return services.save(service).withStats(0, null, 0);
    }

    public ServiceOffer update(UUID serviceId, ServiceInput input) {
        ServiceOffer service = owned(serviceId, input.actor());
        if (input.career() != service.getCareer()) requireCanOffer(input.actor(), input.career());
        service.describe(input.career(), input.title(), input.summary(), input.includes(), checkedPrice(input), currencyOf(input.currency()), input.deliveryDays());
        services.save(service);
        return get(serviceId);
    }

    /** Pausing stops new requests; work already agreed carries on. */
    public ServiceOffer setActive(UUID serviceId, ServiceAction action) {
        ServiceOffer service = owned(serviceId, action.actor());
        if (Boolean.TRUE.equals(action.active())) requireCanOffer(action.actor(), service.getCareer());
        service.setActive(Boolean.TRUE.equals(action.active()));
        services.save(service);
        return get(serviceId);
    }

    @Transactional
    public ServiceRequest request(UUID serviceId, ServiceAction action) {
        Actor actor = action.actor();
        ServiceOffer service = get(serviceId);
        if (service.getOwnerId().equals(actor.id())) {
            throw new NotAllowedException("This is your own service.");
        }
        if (!service.isActive()) {
            throw new NotAllowedException("This service isn't taking requests right now.");
        }
        String brief = action.text() == null ? "" : action.text().trim();
        if (brief.length() < 30) {
            throw new NotAllowedException("Describe what you need in at least 30 characters.");
        }
        if (requests.existsByServiceIdAndClientIdAndStatusIn(serviceId, actor.id(), EnumSet.of(REQUESTED, ACCEPTED, DELIVERED))) {
            throw new NotAllowedException("You already have an open request for this service.");
        }
        ServiceRequest saved = requests.save(new ServiceRequest(service, actor.id(), actor.displayName(), brief));
        notifier.send(service.getOwnerId(), actor.displayName() + " asked for “" + service.getTitle() + "”.",
                "/services/requests/" + saved.getId());
        return saved;
    }

    public MyServiceRequests mine(Actor actor) {
        return new MyServiceRequests(requests.findByClientIdOrderByUpdatedAtDesc(actor.id()),
                requests.findByOwnerIdOrderByUpdatedAtDesc(actor.id()));
    }

    public ServiceThread thread(UUID requestId, Actor actor) {
        ServiceRequest request = involving(requestId, actor);
        return new ServiceThread(request, messages.findByRequestIdOrderByCreatedAtAsc(requestId));
    }

    @Transactional
    public ServiceThread message(UUID requestId, ServiceAction action) {
        Actor actor = action.actor();
        ServiceRequest request = involving(requestId, actor);
        String body = action.text() == null ? "" : action.text().trim();
        if (body.isEmpty()) throw new NotAllowedException("Write a message first.");
        messages.save(new RequestMessage(requestId, actor.id(), actor.displayName(), body));
        request.touch();
        requests.save(request);
        notifier.send(otherSide(request, actor.id()), actor.displayName() + " wrote about “" + request.getServiceTitle() + "”.",
                "/services/requests/" + requestId);
        return thread(requestId, actor);
    }

    @Transactional
    public ServiceThread move(UUID requestId, ServiceAction action) {
        Actor actor = action.actor();
        ServiceRequest request = involving(requestId, actor);
        ServiceRequestStatus next = action.status();
        boolean owner = request.getOwnerId().equals(actor.id());
        Set<ServiceRequestStatus> allowed = (owner ? OWNER_MOVES : CLIENT_MOVES).getOrDefault(request.getStatus(), Set.of());
        if (next == null || !allowed.contains(next)) {
            throw new NotAllowedException("That step isn't possible right now.");
        }
        // Work starts once the buyer has paid, and Gummi holds the money until they confirm it.
        if (next == DELIVERED && !"PAID".equals(request.getPayment())) {
            throw new NotAllowedException("Wait for the payment before delivering. Gummi holds it until the work is confirmed.");
        }
        if (next == CANCELLED && "PAID".equals(request.getPayment())) {
            payments.refund("SERVICE_REQUEST", request.getId(), request.getClientId(), "The request was cancelled before delivery");
            request.setPayment("REFUNDED");
        }
        if (next == COMPLETED && "PAID".equals(request.getPayment())) {
            payments.release("SERVICE_REQUEST", request.getId());
            request.setPayment("RELEASED");
        }
        if (next == DELIVERED) {
            String link = action.link() == null ? "" : action.link().trim();
            if (!link.isEmpty() && !link.matches("https?://\\S+")) {
                throw new NotAllowedException("The delivery link should start with http:// or https://");
            }
            request.deliver(link.isEmpty() ? null : link);
        } else {
            request.moveTo(next);
        }
        requests.save(request);
        notifier.send(otherSide(request, actor.id()), statusNote(request, actor.displayName()), "/services/requests/" + requestId);
        return thread(requestId, actor);
    }

    @Transactional
    public ServiceThread review(UUID requestId, ServiceAction action) {
        Actor actor = action.actor();
        ServiceRequest request = involving(requestId, actor);
        if (!request.getClientId().equals(actor.id())) {
            throw new NotAllowedException("Reviews come from the person who asked for the work.");
        }
        if (request.getStatus() != COMPLETED) {
            throw new NotAllowedException("You can review once the work is complete.");
        }
        if (request.getRating() != null) {
            throw new NotAllowedException("You've already reviewed this.");
        }
        if (action.rating() == null) throw new NotAllowedException("Choose a rating from 1 to 5.");
        String text = action.text() == null || action.text().isBlank() ? null : action.text().trim();
        if (text != null && text.length() > 800) throw new NotAllowedException("Keep the review under 800 characters.");
        request.rate(action.rating(), text);
        requests.save(request);
        notifier.send(request.getOwnerId(), request.getClientName() + " reviewed “" + request.getServiceTitle() + "”.",
                "/services/" + request.getServiceId());
        return thread(requestId, actor);
    }

    private static String currencyOf(String currency) {
        return currency == null || currency.isBlank() ? "USD" : currency;
    }

    /** Dollar prices up to $100,000; franc prices start at 500 RWF, below which a payment costs more than it's worth. */
    private static int checkedPrice(ServiceInput input) {
        boolean francs = "RWF".equals(input.currency());
        if (francs && input.price() < 500) throw new NotAllowedException("Prices in RWF start at 500.");
        if (!francs && input.price() > 100000) throw new NotAllowedException("Keep the price under $100,000.");
        return input.price();
    }

    /** Members offer what they've passed the three checks in; Experts have earned their standing. */
    private void requireCanOffer(Actor actor, CareerCategory career) {
        if ("EXPERT".equals(actor.role())) return;
        if (!"MEMBER".equals(actor.role())) {
            throw new NotAllowedException("Services are offered by Professionals and Experts.");
        }
        if (!trust.professionalCareersOf(actor.id()).contains(career.name())) {
            throw new NotAllowedException("Become a Professional in this career to offer services in it.");
        }
    }

    /** For the payment service: what this request costs, if the buyer can pay for it now. */
    public java.util.Map<String, Object> quote(UUID requestId, UUID payerId) {
        ServiceRequest request = requests.findById(requestId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that request."));
        if (!request.getClientId().equals(payerId)) throw new NotAllowedException("Only the person who asked can pay.");
        if (request.getStatus() != ACCEPTED) throw new NotAllowedException("You can pay once the request is accepted.");
        if (!"UNPAID".equals(request.getPayment())) throw new NotAllowedException("This request is already paid.");
        return java.util.Map.of("price", request.getPrice(), "currency", request.getCurrency(),
                "payeeId", request.getOwnerId().toString(), "title", request.getServiceTitle());
    }

    /** The payment service reporting that money arrived, or went back. */
    @Transactional
    public void paymentChanged(UUID requestId, String payment) {
        ServiceRequest request = requests.findById(requestId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that request."));
        if ("PAID".equals(payment) && request.getStatus() != ACCEPTED) {
            throw new NotAllowedException("This request can't take a payment any more.");
        }
        request.setPayment(payment);
        requests.save(request);
        if ("PAID".equals(payment)) {
            messages.save(new RequestMessage(requestId, request.getClientId(), request.getClientName(),
                    String.format("Paid %,d %s", request.getPrice(), request.getCurrency()) + ". Gummi holds it until I confirm the work is done."));
        }
    }

    /** Gummi takes down a service after a report. Requests already made keep their threads. */
    public ServiceOffer remove(UUID serviceId) {
        ServiceOffer service = services.findById(serviceId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that service."));
        service.remove();
        return services.save(service);
    }

    private ServiceOffer owned(UUID serviceId, Actor actor) {
        ServiceOffer service = services.findById(serviceId)
                .filter(s -> !s.isRemoved())
                .orElseThrow(() -> new NotFoundException("We couldn't find that service."));
        if (!service.getOwnerId().equals(actor.id())) throw new NotAllowedException("Only its owner can change this service.");
        return service;
    }

    private ServiceRequest involving(UUID requestId, Actor actor) {
        ServiceRequest request = requests.findById(requestId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that request."));
        // Someone outside the request learns nothing, not even that it exists.
        if (!request.involves(actor.id())) throw new NotFoundException("We couldn't find that request.");
        return request;
    }

    private static UUID otherSide(ServiceRequest request, UUID actorId) {
        return request.getOwnerId().equals(actorId) ? request.getClientId() : request.getOwnerId();
    }

    private static String statusNote(ServiceRequest request, String who) {
        String title = "“" + request.getServiceTitle() + "”";
        return switch (request.getStatus()) {
            case ACCEPTED -> who + " accepted your request for " + title + ".";
            case DECLINED -> who + " can't take on " + title + " this time.";
            case DELIVERED -> who + " delivered " + title + ". Have a look and confirm.";
            case COMPLETED -> who + " confirmed " + title + " is complete.";
            case CANCELLED -> who + " cancelled the request for " + title + ".";
            case REQUESTED -> who + " updated " + title + ".";
        };
    }

    private static ServiceOffer withStats(ServiceOffer service, List<ServiceRequest> completed) {
        List<Integer> ratings = completed.stream().map(ServiceRequest::getRating).filter(r -> r != null).toList();
        Double average = ratings.isEmpty() ? null
                : Math.round(ratings.stream().mapToInt(Integer::intValue).average().orElse(0) * 10) / 10.0;
        return service.withStats(completed.size(), average, ratings.size());
    }
}
