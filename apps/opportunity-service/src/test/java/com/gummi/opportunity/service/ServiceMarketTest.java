package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.ServiceAction;
import com.gummi.opportunity.dto.ServiceInput;
import com.gummi.opportunity.model.*;
import com.gummi.opportunity.repository.RequestMessageRepository;
import com.gummi.opportunity.repository.ServiceOfferRepository;
import com.gummi.opportunity.repository.ServiceRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.eq;

class ServiceMarketTest {

    private final UUID ownerId = UUID.randomUUID();
    private final UUID clientId = UUID.randomUUID();
    private final UUID strangerId = UUID.randomUUID();
    private final UUID serviceId = UUID.randomUUID();
    private final UUID requestId = UUID.randomUUID();

    private ServiceOfferRepository services;
    private ServiceRequestRepository requests;
    private TrustClient trust;
    private PaymentClient payments;
    private ServiceMarket market;
    private ServiceOffer service;
    private ServiceRequest current;

    @BeforeEach
    void setUp() {
        services = mock(ServiceOfferRepository.class);
        requests = mock(ServiceRequestRepository.class);
        RequestMessageRepository messages = mock(RequestMessageRepository.class);
        trust = mock(TrustClient.class);
        payments = mock(PaymentClient.class);
        market = new ServiceMarket(services, requests, messages, trust, mock(Notifier.class), payments);

        service = new ServiceOffer(ownerId, "Ines");
        service.describe(CareerCategory.MOTION_DESIGN, "Explainer", "A ninety second explainer for your product or service.", "Script\nAnimation", 150, "USD", 7);
        ReflectionTestUtils.setField(service, "id", serviceId);
        when(services.findById(serviceId)).thenReturn(Optional.of(service));
        when(services.save(any())).thenAnswer(call -> call.getArgument(0));
        when(requests.save(any())).thenAnswer(call -> {
            ServiceRequest saved = call.getArgument(0);
            if (saved.getId() == null) ReflectionTestUtils.setField(saved, "id", requestId);
            return current = saved;
        });
        when(requests.findById(requestId)).thenAnswer(call -> Optional.ofNullable(current));
        when(requests.findByServiceIdAndStatusOrderByUpdatedAtDesc(any(), any())).thenReturn(List.of());
        when(trust.professionalCareersOf(ownerId)).thenReturn(List.of("MOTION_DESIGN"));
    }

    @Test
    void noDeliveryBeforePayment() {
        requested();
        market.move(requestId, act(ownerId, null, ServiceRequestStatus.ACCEPTED));
        assertThrows(NotAllowedException.class, () -> market.move(requestId, act(ownerId, null, ServiceRequestStatus.DELIVERED)));
    }

    @Test
    void confirmingTheWorkReleasesThePayment() {
        requested();
        market.move(requestId, act(ownerId, null, ServiceRequestStatus.ACCEPTED));
        market.paymentChanged(requestId, "PAID");
        market.move(requestId, act(ownerId, null, ServiceRequestStatus.DELIVERED));
        market.move(requestId, act(clientId, null, ServiceRequestStatus.COMPLETED));
        verify(payments).release("SERVICE_REQUEST", requestId);
        assertEquals("RELEASED", current.getPayment());
    }

    @Test
    void cancellingAfterPayingRefunds() {
        requested();
        market.move(requestId, act(ownerId, null, ServiceRequestStatus.ACCEPTED));
        market.paymentChanged(requestId, "PAID");
        market.move(requestId, act(clientId, null, ServiceRequestStatus.CANCELLED));
        verify(payments).refund(eq("SERVICE_REQUEST"), eq(requestId), eq(clientId), any());
        assertEquals("REFUNDED", current.getPayment());
    }

    @Test
    void onlyTheBuyerCanPayAndOnlyOnceAccepted() {
        requested();
        assertThrows(NotAllowedException.class, () -> market.quote(requestId, clientId));
        market.move(requestId, act(ownerId, null, ServiceRequestStatus.ACCEPTED));
        assertThrows(NotAllowedException.class, () -> market.quote(requestId, strangerId));
        assertEquals(150, market.quote(requestId, clientId).get("price"));
    }

    private ServiceInput offer(UUID who, String role, CareerCategory career) {
        return new ServiceInput(who, "Ines", role, career, "Explainer", "A ninety second explainer for your product or service.", "Script", 150, "USD", 7);
    }

    private ServiceAction act(UUID who, String text, ServiceRequestStatus status) {
        return new ServiceAction(who, "Person", "MEMBER", text, status, null, null, null);
    }

    private void requested() {
        market.request(serviceId, act(clientId, "I need a short explainer for our savings app launch.", null));
    }

    @Test
    void aProfessionalOffersInTheirCareer() {
        assertNotNull(market.create(offer(ownerId, "MEMBER", CareerCategory.MOTION_DESIGN)));
    }

    @Test
    void notInACareerTheyHaventPassed() {
        assertThrows(NotAllowedException.class, () -> market.create(offer(ownerId, "MEMBER", CareerCategory.ANIMATION)));
    }

    @Test
    void organizationsDontOfferServices() {
        assertThrows(NotAllowedException.class, () -> market.create(offer(ownerId, "ORGANIZATION", CareerCategory.MOTION_DESIGN)));
    }

    @Test
    void youCantRequestYourOwnService() {
        assertThrows(NotAllowedException.class, () -> market.request(serviceId, act(ownerId, "Asking myself for a thirty character brief.", null)));
    }

    @Test
    void aPausedServiceTakesNoRequests() {
        service.setActive(false);
        assertThrows(NotAllowedException.class, this::requested);
    }

    @Test
    void oneOpenRequestAtATime() {
        when(requests.existsByServiceIdAndClientIdAndStatusIn(any(), any(), any())).thenReturn(true);
        assertThrows(NotAllowedException.class, this::requested);
    }

    @Test
    void aStrangerCantSeeTheThread() {
        requested();
        assertThrows(NotFoundException.class, () -> market.thread(requestId, act(strangerId, null, null).actor()));
    }

    @Test
    void theWorkMovesFromAskedToDone() {
        requested();
        market.move(requestId, act(ownerId, null, ServiceRequestStatus.ACCEPTED));
        market.paymentChanged(requestId, "PAID");
        market.move(requestId, new ServiceAction(ownerId, "Ines", "MEMBER", null, ServiceRequestStatus.DELIVERED, "https://vimeo.com/1", null, null));
        market.move(requestId, act(clientId, null, ServiceRequestStatus.COMPLETED));
        market.review(requestId, new ServiceAction(clientId, "Client", "MEMBER", "Clear and on time.", null, null, 5, null));

        assertEquals(ServiceRequestStatus.COMPLETED, current.getStatus());
        assertEquals(5, current.getRating());
        assertEquals("https://vimeo.com/1", current.getDeliveryLink());
    }

    @Test
    void theClientCantMarkTheirOwnRequestDelivered() {
        requested();
        market.move(requestId, act(ownerId, null, ServiceRequestStatus.ACCEPTED));
        assertThrows(NotAllowedException.class, () -> market.move(requestId, act(clientId, null, ServiceRequestStatus.DELIVERED)));
    }

    @Test
    void theOwnerCantConfirmTheirOwnWork() {
        requested();
        market.move(requestId, act(ownerId, null, ServiceRequestStatus.ACCEPTED));
        market.paymentChanged(requestId, "PAID");
        market.move(requestId, act(ownerId, null, ServiceRequestStatus.DELIVERED));
        assertThrows(NotAllowedException.class, () -> market.move(requestId, act(ownerId, null, ServiceRequestStatus.COMPLETED)));
    }

    @Test
    void onlyFinishedWorkCanBeReviewed() {
        requested();
        assertThrows(NotAllowedException.class,
                () -> market.review(requestId, new ServiceAction(clientId, "Client", "MEMBER", "Great.", null, null, 5, null)));
    }

    @Test
    void theOwnerCantReviewThemselves() {
        requested();
        market.move(requestId, act(ownerId, null, ServiceRequestStatus.ACCEPTED));
        market.paymentChanged(requestId, "PAID");
        market.move(requestId, act(ownerId, null, ServiceRequestStatus.DELIVERED));
        market.move(requestId, act(clientId, null, ServiceRequestStatus.COMPLETED));
        assertThrows(NotAllowedException.class,
                () -> market.review(requestId, new ServiceAction(ownerId, "Ines", "MEMBER", "Brilliant work by me.", null, null, 5, null)));
    }
}
