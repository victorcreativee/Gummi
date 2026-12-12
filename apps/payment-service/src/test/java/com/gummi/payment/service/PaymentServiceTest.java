package com.gummi.payment.service;

import com.gummi.payment.dto.PaymentRequest;
import com.gummi.payment.model.Payment;
import com.gummi.payment.model.Money;
import com.gummi.payment.provider.PaymentProvider;
import com.gummi.payment.provider.TestProvider;
import com.gummi.payment.repository.PaymentRepository;
import com.gummi.payment.repository.PayoutMethodRepository;
import com.gummi.payment.repository.PayoutRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class PaymentServiceTest {

    private final UUID buyer = UUID.randomUUID();
    private final UUID seller = UUID.randomUUID();
    private final UUID request = UUID.randomUUID();

    private PaymentRepository payments;
    private PayoutRepository payouts;
    private DomainClient domain;
    private PaymentProvider provider;
    private PaymentService service;
    private final Map<String, Payment> byRef = new HashMap<>();

    private PaymentService with(PaymentProvider p) {
        return new PaymentService(payments, payouts, mock(PayoutMethodRepository.class), domain, Optional.ofNullable(p),
                "http://localhost:6030", "the-shared-secret");
    }

    @BeforeEach
    void setUp() {
        payments = mock(PaymentRepository.class);
        payouts = mock(PayoutRepository.class);
        domain = mock(DomainClient.class);
        provider = mock(PaymentProvider.class);
        when(provider.name()).thenReturn("flutterwave");
        when(provider.checkout(any(), anyString(), anyString(), anyString())).thenReturn(new PaymentProvider.Checkout("https://checkout.flutterwave.com/x", null));
        when(payments.save(any())).thenAnswer(call -> {
            Payment p = call.getArgument(0);
            if (p.getId() == null) ReflectionTestUtils.setField(p, "id", UUID.randomUUID());
            byRef.put(p.getTxRef(), p);
            return p;
        });
        when(payments.findByTxRef(anyString())).thenAnswer(call -> Optional.ofNullable(byRef.get(call.<String>getArgument(0))));
        when(payments.findByPurposeAndPurposeIdAndStatusIn(any(), any(), any())).thenAnswer(call -> byRef.values().stream()
                .filter(p -> p.getPurposeId().equals(call.getArgument(1)) && ((Collection<?>) call.getArgument(2)).contains(p.getStatus())).toList());
        when(domain.quoteServiceRequest(request, buyer)).thenReturn(new DomainClient.Quote(15000, "RWF", seller, "Explainer", null));
        service = with(provider);
    }

    private PaymentRequest as(UUID who) {
        return new PaymentRequest(who, "Studio", "ORGANIZATION", "studio@example.test", Payment.Purpose.SERVICE_REQUEST, request,
                null, null, null, null, null);
    }

    private String checkout() {
        return String.valueOf(service.checkout(as(buyer)).get("txRef"));
    }

    private void providerSays(boolean ok, String txRef, double amount, String currency) {
        when(provider.verify(any(), any())).thenReturn(new PaymentProvider.Verified(ok, txRef, "fw-1", amount, currency));
    }

    private PaymentRequest returning(String txRef) {
        return new PaymentRequest(buyer, "Studio", "ORGANIZATION", "studio@example.test", null, null, txRef, "fw-1", null, null, null);
    }

    @Test
    void thePriceComesFromTheServiceNotTheBrowser() {
        String ref = checkout();
        Payment p = byRef.get(ref);
        assertEquals(15000, p.getAmount());
        assertEquals("RWF", p.getCurrency());
        assertEquals(Money.fee(15000, "RWF"), p.getFeeMinor());
        assertEquals(15000 - 1800, p.getPayeeMinor());
    }

    @Test
    void nothingIsPaidUntilTheProviderConfirms() {
        String ref = checkout();
        providerSays(false, ref, 15000, "RWF");
        assertEquals(Payment.Status.PENDING, service.confirm(returning(ref)).getStatus());
        verify(domain, never()).servicePaid(any(), any());
    }

    @Test
    void aPaymentForLessThanThePriceIsNotAccepted() {
        String ref = checkout();
        providerSays(true, ref, 100, "RWF");
        assertEquals(Payment.Status.PENDING, service.confirm(returning(ref)).getStatus());
    }

    @Test
    void aPaymentInAnotherCurrencyIsNotAccepted() {
        String ref = checkout();
        providerSays(true, ref, 15000, "USD");
        assertEquals(Payment.Status.PENDING, service.confirm(returning(ref)).getStatus());
    }

    @Test
    void aConfirmedPaymentIsHeldAndTheServiceIsTold() {
        String ref = checkout();
        providerSays(true, ref, 15000, "RWF");
        assertEquals(Payment.Status.PAID, service.confirm(returning(ref)).getStatus());
        verify(domain).servicePaid(request, "PAID");
    }

    @Test
    void someoneElseCantConfirmYourPayment() {
        String ref = checkout();
        PaymentRequest other = new PaymentRequest(UUID.randomUUID(), "X", "MEMBER", "x@example.test", null, null, ref, "fw-1", null, null, null);
        assertThrows(IllegalArgumentException.class, () -> service.confirm(other));
    }

    @Test
    void releasingMakesAPayoutForThePayee() {
        String ref = checkout();
        providerSays(true, ref, 15000, "RWF");
        service.confirm(returning(ref));
        service.release(Payment.Purpose.SERVICE_REQUEST, request);
        assertEquals(Payment.Status.RELEASED, byRef.get(ref).getStatus());
        verify(payouts).save(argThat(p -> p.getPayeeId().equals(seller) && p.getAmountMinor() == 13200));
    }

    @Test
    void cancellingBeforeTheWorkRefunds() {
        String ref = checkout();
        providerSays(true, ref, 15000, "RWF");
        service.confirm(returning(ref));
        service.refund(Payment.Purpose.SERVICE_REQUEST, request, null, "Cancelled");
        assertEquals(Payment.Status.REFUNDED, byRef.get(ref).getStatus());
        verify(provider).refund(any());
    }

    @Test
    void ifTheSeatIsGoneThePaymentGoesBack() {
        UUID session = UUID.randomUUID();
        when(domain.quoteSeat(session, buyer, "MEMBER")).thenReturn(new DomainClient.Quote(5, "USD", seller, "Live critique", "2030-01-01T10:00:00Z"));
        doThrow(new IllegalArgumentException("This session is full.")).when(domain).seatPaid(any(), any(), any());
        String ref = String.valueOf(service.checkout(new PaymentRequest(buyer, "Ines", "MEMBER", "ines@example.test",
                Payment.Purpose.SESSION_SEAT, session, null, null, null, null, null)).get("txRef"));
        providerSays(true, ref, 5, "USD");
        service.confirm(returning(ref));
        assertEquals(Payment.Status.REFUNDED, byRef.get(ref).getStatus());
    }

    @Test
    void webhooksWithoutTheSecretAreRefused() {
        assertThrows(SecurityException.class, () -> service.webhook("wrong", Map.of("event", "charge.completed")));
        assertThrows(SecurityException.class, () -> service.webhook(null, Map.of()));
    }

    @Test
    void aGenuineWebhookSettlesThePayment() {
        String ref = checkout();
        providerSays(true, ref, 15000, "RWF");
        service.webhook("the-shared-secret", Map.of("event", "charge.completed", "data", Map.of("tx_ref", ref, "id", 77, "status", "successful")));
        assertEquals(Payment.Status.PAID, byRef.get(ref).getStatus());
    }

    @Test
    void withoutAProviderNothingCanBePaid() {
        assertThrows(IllegalArgumentException.class, () -> with(null).checkout(as(buyer)));
    }

    @Test
    void testPaymentsOnlyWorkInTestMode() {
        String ref = checkout();
        assertThrows(IllegalArgumentException.class, () -> service.completeTest(returning(ref)));
        PaymentService local = with(new TestProvider("http://localhost:6030"));
        String localRef = String.valueOf(local.checkout(as(buyer)).get("txRef"));
        assertEquals(Payment.Status.PAID, local.completeTest(returning(localRef)).getStatus());
    }

    @Test
    void youCantPayTwice() {
        String ref = checkout();
        providerSays(true, ref, 15000, "RWF");
        service.confirm(returning(ref));
        assertThrows(IllegalArgumentException.class, this::checkout);
    }

    @Test
    void aPesapalNoticeOnlySettlesTheCheckoutItBelongsTo() {
        when(provider.checkout(any(), anyString(), anyString(), anyString()))
                .thenReturn(new PaymentProvider.Checkout("https://cybqa.pesapal.com/x", "track-1"));
        String ref = checkout();
        providerSays(true, ref, 15000, "RWF");

        assertFalse(service.pesapalNotice("someone-elses-order", ref));
        assertEquals(Payment.Status.PENDING, byRef.get(ref).getStatus());

        assertTrue(service.pesapalNotice("track-1", ref));
        assertEquals(Payment.Status.PAID, byRef.get(ref).getStatus());
        // Gummi asked about its own stored order, not an id from the notice.
        verify(provider).verify(eq("track-1"), eq(ref));
    }

    @Test
    void aRefundThatTakesTimeSaysSo() {
        String ref = checkout();
        providerSays(true, ref, 15000, "RWF");
        service.confirm(returning(ref));
        when(provider.refund(any())).thenReturn("Pesapal is sending the money back.");
        service.refund(Payment.Purpose.SERVICE_REQUEST, request, null, "Cancelled");
        assertEquals(Payment.Status.REFUNDED, byRef.get(ref).getStatus());
        assertTrue(byRef.get(ref).getNote().contains("Pesapal is sending"));
        verify(domain).tell(eq(buyer), contains("is being refunded"), anyString());
    }
}
