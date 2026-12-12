package com.gummi.payment.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Money a buyer paid through Gummi. Gummi holds it until the work is done (a service the buyer
 * confirms, or a session that has ended), then releases it to the payee, or refunds it.
 */
@Entity
@Table(name = "payments", uniqueConstraints = @UniqueConstraint(columnNames = "txRef"))
public class Payment {

    public enum Purpose { SERVICE_REQUEST, SESSION_SEAT }

    public enum Status { PENDING, PAID, RELEASED, REFUNDED, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Guards against the browser's return and the provider's webhook both settling one payment. */
    @Version
    private long version;

    @Column(nullable = false, length = 60)
    private String txRef;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Purpose purpose;

    @Column(nullable = false)
    private UUID purposeId;

    @Column(nullable = false)
    private UUID payerId;

    @Column(nullable = false, length = 120)
    private String payerName;

    @Column(nullable = false)
    private UUID payeeId;

    @Column(nullable = false, length = 160)
    private String title;

    /** In whole units of the currency, as the price was shown. */
    @Column(nullable = false)
    private int amount;

    @Column(nullable = false, length = 3)
    private String currency;

    /** Gummi's share and the payee's share, in the currency's smallest unit. */
    @Column(nullable = false)
    private long feeMinor;

    @Column(nullable = false)
    private long payeeMinor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.PENDING;

    @Column(nullable = false, length = 20)
    private String provider;

    @Column(length = 60)
    private String providerTxId;

    /** The provider's own id for the checkout, when it has one (Pesapal's order tracking id). */
    @Column(length = 80)
    private String providerRef;

    /** False until the service or session knows it was paid; retried until it does. */
    @Column(nullable = false)
    private boolean fulfilled;

    /** For seats: the session's end, after which the money goes to the host. */
    private Instant releaseAfter;

    @Column(length = 300)
    private String note;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant paidAt;
    private Instant releasedAt;
    private Instant refundedAt;

    protected Payment() {
    }

    public Payment(String txRef, Purpose purpose, UUID purposeId, UUID payerId, String payerName, UUID payeeId, String title,
                   int amount, String currency, long feeMinor, String provider, Instant releaseAfter) {
        this.txRef = txRef;
        this.purpose = purpose;
        this.purposeId = purposeId;
        this.payerId = payerId;
        this.payerName = payerName;
        this.payeeId = payeeId;
        this.title = title;
        this.amount = amount;
        this.currency = currency;
        this.feeMinor = feeMinor;
        this.payeeMinor = (long) amount * Money.minorUnits(currency) - feeMinor;
        this.provider = provider;
        this.releaseAfter = releaseAfter;
    }

    public void paid(String providerTxId) {
        this.status = Status.PAID;
        this.providerTxId = providerTxId;
        this.paidAt = Instant.now();
    }

    public void startedAs(String providerRef) {
        this.providerRef = providerRef;
    }

    public void failed(String note) {
        this.status = Status.FAILED;
        this.note = note;
    }

    public void released() {
        this.status = Status.RELEASED;
        this.releasedAt = Instant.now();
    }

    public void refunded(String note) {
        this.status = Status.REFUNDED;
        this.note = note;
        this.refundedAt = Instant.now();
    }

    public void fulfil() {
        this.fulfilled = true;
    }

    public UUID getId() { return id; }
    public String getTxRef() { return txRef; }
    public Purpose getPurpose() { return purpose; }
    public UUID getPurposeId() { return purposeId; }
    public UUID getPayerId() { return payerId; }
    public String getPayerName() { return payerName; }
    public UUID getPayeeId() { return payeeId; }
    public String getTitle() { return title; }
    public int getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public long getFeeMinor() { return feeMinor; }
    public long getPayeeMinor() { return payeeMinor; }
    public Status getStatus() { return status; }
    public String getProvider() { return provider; }
    public String getProviderTxId() { return providerTxId; }
    public String getProviderRef() { return providerRef; }
    public boolean isFulfilled() { return fulfilled; }
    public Instant getReleaseAfter() { return releaseAfter; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPaidAt() { return paidAt; }
    public Instant getReleasedAt() { return releasedAt; }
    public Instant getRefundedAt() { return refundedAt; }
}
