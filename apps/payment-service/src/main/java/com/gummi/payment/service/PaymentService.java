package com.gummi.payment.service;

import com.gummi.payment.dto.MyMoney;
import com.gummi.payment.dto.PaymentRequest;
import com.gummi.payment.model.Money;
import com.gummi.payment.model.Payment;
import com.gummi.payment.model.Payout;
import com.gummi.payment.model.PayoutMethod;
import com.gummi.payment.provider.PaymentProvider;
import com.gummi.payment.provider.TestProvider;
import com.gummi.payment.repository.PaymentRepository;
import com.gummi.payment.repository.PayoutMethodRepository;
import com.gummi.payment.repository.PayoutRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static com.gummi.payment.model.Payment.Purpose.SERVICE_REQUEST;
import static com.gummi.payment.model.Payment.Purpose.SESSION_SEAT;
import static com.gummi.payment.model.Payment.Status.*;

/**
 * Takes payments for services and seats, holds them, and releases or refunds them. A payment is
 * only treated as made once the provider confirms it on the server; the browser's word never counts.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final Duration GIVE_UP_PENDING = Duration.ofDays(1);

    private final PaymentRepository payments;
    private final PayoutRepository payouts;
    private final PayoutMethodRepository methods;
    private final DomainClient domain;
    private final Optional<PaymentProvider> provider;
    private final String webUrl;
    private final String webhookHash;

    @org.springframework.beans.factory.annotation.Autowired
    public PaymentService(
            PaymentRepository payments,
            PayoutRepository payouts,
            PayoutMethodRepository methods,
            DomainClient domain,
            com.gummi.payment.provider.ProviderChoice choice,
            @Value("${gummi.web-url}") String webUrl,
            @Value("${gummi.payments.flutterwave.webhook-hash:}") String webhookHash
    ) {
        this(payments, payouts, methods, domain, choice.provider(), webUrl, webhookHash);
    }

    PaymentService(
            PaymentRepository payments,
            PayoutRepository payouts,
            PayoutMethodRepository methods,
            DomainClient domain,
            Optional<PaymentProvider> provider,
            String webUrl,
            String webhookHash
    ) {
        this.payments = payments;
        this.payouts = payouts;
        this.methods = methods;
        this.domain = domain;
        this.provider = provider;
        this.webUrl = webUrl;
        this.webhookHash = webhookHash;
    }

    public Map<String, Object> checkout(PaymentRequest request) {
        PaymentProvider pay = provider.orElseThrow(() -> new IllegalArgumentException("Payments aren't set up on Gummi yet."));
        if (request.purpose() == null || request.purposeId() == null) throw new IllegalArgumentException("Say what you're paying for.");
        if (request.actorEmail() == null || request.actorEmail().isBlank()) throw new IllegalArgumentException("Log in again, then try paying.");
        boolean alreadyPaid = payments.findByPurposeAndPurposeIdAndStatusIn(request.purpose(), request.purposeId(), EnumSet.of(PAID, RELEASED))
                .stream().anyMatch(p -> p.getPayerId().equals(request.actorId()));
        if (alreadyPaid) throw new IllegalArgumentException("You've already paid for this.");

        DomainClient.Quote quote = request.purpose() == SERVICE_REQUEST
                ? domain.quoteServiceRequest(request.purposeId(), request.actorId())
                : domain.quoteSeat(request.purposeId(), request.actorId(), request.actorRole());
        if (quote.price() <= 0) throw new IllegalArgumentException("This is free, so there's nothing to pay.");
        if (!Money.supported(quote.currency())) throw new IllegalArgumentException("Gummi takes US dollars and Rwandan francs.");

        String name = request.actorName() == null || request.actorName().isBlank() ? "Gummi member" : request.actorName().trim();
        Payment payment = payments.save(new Payment("gummi-" + UUID.randomUUID(), request.purpose(), request.purposeId(),
                request.actorId(), name, quote.payeeId(), quote.title(), quote.price(), quote.currency(),
                Money.fee(quote.price(), quote.currency()), pay.name(),
                quote.endsAt() == null ? null : Instant.parse(quote.endsAt())));
        PaymentProvider.Checkout started;
        try {
            started = pay.checkout(payment, request.actorEmail(), name, webUrl + "/payments/return");
        } catch (RuntimeException e) {
            log.warn("Checkout didn't start for {}: {}", payment.getTxRef(), e.getMessage());
            payment.failed("The checkout didn't open.");
            payments.save(payment);
            throw new IllegalArgumentException("The payment page didn't open. Nothing was charged; try again in a minute.");
        }
        if (started.providerRef() != null) {
            payment.startedAs(started.providerRef());
            payments.save(payment);
        }
        return Map.of("link", started.link(), "txRef", payment.getTxRef());
    }

    /** The buyer came back from the checkout. Their word is only a reason to ask the provider. */
    public Payment confirm(PaymentRequest request) {
        Payment payment = mine(request.txRef(), request.actorId());
        return settle(payment, request.transactionId());
    }

    /** Flutterwave's own message. The shared secret header must match, compared in constant time. */
    public void webhook(String hash, Map<String, Object> body) {
        if (webhookHash.isBlank() || hash == null
                || !MessageDigest.isEqual(webhookHash.getBytes(StandardCharsets.UTF_8), hash.getBytes(StandardCharsets.UTF_8))) {
            throw new SecurityException("Not from Flutterwave.");
        }
        if (!"charge.completed".equals(body.get("event")) || !(body.get("data") instanceof Map<?, ?> data)) return;
        payments.findByTxRef(String.valueOf(data.get("tx_ref"))).ifPresent(p -> settle(p, String.valueOf(data.get("id"))));
    }

    /**
     * Pesapal's notice that a payment changed. It isn't signed, so it only says which payment to
     * look at: Gummi asks Pesapal itself, using the tracking id it stored at checkout.
     */
    public boolean pesapalNotice(String trackingId, String merchantReference) {
        if (trackingId == null || merchantReference == null) return false;
        Optional<Payment> payment = payments.findByTxRef(merchantReference)
                .filter(p -> trackingId.equals(p.getProviderRef()));
        payment.ifPresent(p -> settle(p, null));
        return payment.isPresent();
    }

    /** Local test mode only: the test checkout's Pay button. */
    public Payment completeTest(PaymentRequest request) {
        if (!(provider.orElse(null) instanceof TestProvider test)) throw new IllegalArgumentException("Test payments are off.");
        Payment payment = mine(request.txRef(), request.actorId());
        test.markPaid(payment.getTxRef());
        return settle(payment, null);
    }

    /** Service work confirmed, or a session over: the money goes to the payee, less Gummi's share. */
    public void release(Payment.Purpose purpose, UUID purposeId) {
        for (Payment payment : payments.findByPurposeAndPurposeIdAndStatusIn(purpose, purposeId, EnumSet.of(PAID))) {
            payment.released();
            payments.save(payment);
            payouts.save(new Payout(payment));
            domain.tell(payment.getPayeeId(), "Payment for “" + payment.getTitle() + "” was released to you. Gummi will send it to your payout account.",
                    "/payments");
        }
    }

    /** Cancelled before the work was done: the buyer gets their money back. */
    public void refund(Payment.Purpose purpose, UUID purposeId, UUID payerId, String why) {
        for (Payment payment : payments.findByPurposeAndPurposeIdAndStatusIn(purpose, purposeId, EnumSet.of(PAID))) {
            if (payerId != null && !payment.getPayerId().equals(payerId)) continue;
            refundOne(payment, why);
        }
    }

    public MyMoney money(UUID userId) {
        return new MyMoney(provider.isPresent(), provider.orElse(null) instanceof TestProvider,
                payments.findByPayerIdOrderByCreatedAtDesc(userId).stream().filter(p -> p.getStatus() != PENDING).toList(),
                payouts.findByPayeeIdOrderByCreatedAtDesc(userId), methods.findById(userId).orElse(null));
    }

    public MyMoney setPayoutMethod(PaymentRequest request) {
        String network = request.network() == null ? "" : request.network().trim().toUpperCase();
        String phone = request.phone() == null ? "" : request.phone().replaceAll("[\\s+-]", "");
        String name = request.accountName() == null ? "" : request.accountName().trim();
        if (!network.equals("MTN") && !network.equals("MPS")) throw new IllegalArgumentException("Choose your mobile money network.");
        if (phone.startsWith("07")) phone = "250" + phone.substring(1);
        if (!phone.matches("2507\\d{8}")) throw new IllegalArgumentException("Enter a Rwandan mobile number, like 0788 123 456.");
        if (name.length() < 2) throw new IllegalArgumentException("Enter the name on the mobile money account.");
        PayoutMethod method = methods.findById(request.actorId()).orElseGet(() -> new PayoutMethod(request.actorId()));
        method.set(network, phone, name);
        methods.save(method);
        return money(request.actorId());
    }

    public List<Map<String, Object>> payoutsForAdmin() {
        return payouts.findTop200ByOrderByStatusAscCreatedAtAsc().stream().map(p -> {
            PayoutMethod m = methods.findById(p.getPayeeId()).orElse(null);
            return Map.<String, Object>of("payout", p, "method", m == null ? Map.of() : m);
        }).toList();
    }

    public Payout markSent(UUID payoutId, String reference) {
        Payout payout = payouts.findById(payoutId).orElseThrow(() -> new IllegalArgumentException("We couldn't find that payout."));
        if (payout.getStatus() == Payout.Status.SENT) throw new IllegalArgumentException("This payout was already sent.");
        if (reference == null || reference.isBlank()) throw new IllegalArgumentException("Add the transfer reference.");
        payout.sent(reference.trim());
        domain.tell(payout.getPayeeId(), "Gummi sent you the payment for “" + payout.getTitle() + "”.", "/payments");
        return payouts.save(payout);
    }

    /** Keeps payments moving even when a webhook or a service call goes missing. */
    @Scheduled(fixedDelay = 120_000, initialDelay = 60_000)
    public void tidy() {
        payments.findByStatusAndFulfilledFalse(PAID).forEach(this::fulfil);
        payments.findByStatusAndPurposeAndReleaseAfterBefore(PAID, SESSION_SEAT, Instant.now())
                .forEach(p -> release(SESSION_SEAT, p.getPurposeId()));
        for (Payment pending : payments.findByStatusAndCreatedAtBefore(PENDING, Instant.now().minus(Duration.ofMinutes(2)))) {
            if (pending.getCreatedAt().isBefore(Instant.now().minus(GIVE_UP_PENDING))) {
                pending.failed("Not paid within a day.");
                payments.save(pending);
            } else {
                settle(pending, null);
            }
        }
    }

    private Payment settle(Payment payment, String providerTxId) {
        if (payment.getStatus() != PENDING || provider.isEmpty()) return payment;
        PaymentProvider.Verified verified;
        try {
            // A stored provider id beats anything the browser passed along.
            String providerId = payment.getProviderRef() != null ? payment.getProviderRef() : providerTxId;
            verified = provider.get().verify(providerId, payment.getTxRef());
        } catch (RuntimeException e) {
            log.warn("Couldn't verify {}: {}", payment.getTxRef(), e.getMessage());
            return payment;
        }
        boolean test = provider.get() instanceof TestProvider;
        boolean matches = verified.successful()
                && payment.getTxRef().equals(verified.txRef())
                && (test || payment.getCurrency().equals(verified.currency()))
                && verified.amount() >= payment.getAmount();
        if (!matches) return payment;
        try {
            payment.paid(verified.providerTxId());
            payment = payments.save(payment);
        } catch (ObjectOptimisticLockingFailureException e) {
            // The webhook and the buyer's return arrived together; the other one settled it.
            return payments.findById(payment.getId()).orElseThrow();
        }
        fulfil(payment);
        return payment;
    }

    /** Tells the service or session it's paid. If it can no longer be had, the money goes back. */
    private void fulfil(Payment payment) {
        try {
            if (payment.getPurpose() == SERVICE_REQUEST) domain.servicePaid(payment.getPurposeId(), "PAID");
            else domain.seatPaid(payment.getPurposeId(), payment.getPayerId(), payment.getPayerName());
        } catch (IllegalArgumentException refused) {
            refundOne(payment, refused.getMessage());
            return;
        } catch (RuntimeException unreachable) {
            log.warn("Will retry telling {} about {}", payment.getPurpose(), payment.getTxRef());
            return;
        }
        payment.fulfil();
        payments.save(payment);
        domain.tell(payment.getPayeeId(), payment.getPayerName() + " paid for “" + payment.getTitle() + "”. Gummi holds it until "
                + (payment.getPurpose() == SERVICE_REQUEST ? "they confirm the work is done." : "the session ends."),
                payment.getPurpose() == SERVICE_REQUEST ? "/services" : "/learn/" + payment.getPurposeId());
    }

    private void refundOne(Payment payment, String why) {
        String pending;
        try {
            pending = provider.map(p -> p.refund(payment)).orElse(null);
        } catch (RuntimeException e) {
            log.error("Refund failed for {}: {}", payment.getTxRef(), e.getMessage());
            throw new IllegalArgumentException("The refund didn't go through. Gummi will follow up.");
        }
        payment.refunded(pending == null ? why : (why == null ? pending : why + ". " + pending));
        payments.save(payment);
        if (payment.getPurpose() == SERVICE_REQUEST) {
            try {
                domain.servicePaid(payment.getPurposeId(), "REFUNDED");
            } catch (RuntimeException ignored) {
                // The refund is what counts; the request shows its own state.
            }
        }
        domain.tell(payment.getPayerId(), "Your payment for “" + payment.getTitle() + "” "
                + (pending == null ? "was refunded" : "is being refunded") + (why == null ? "." : ": " + why), "/payments");
    }

    private Payment mine(String txRef, UUID actorId) {
        Payment payment = payments.findByTxRef(txRef == null ? "" : txRef)
                .orElseThrow(() -> new IllegalArgumentException("We couldn't find that payment."));
        if (!payment.getPayerId().equals(actorId)) throw new IllegalArgumentException("We couldn't find that payment.");
        return payment;
    }
}
