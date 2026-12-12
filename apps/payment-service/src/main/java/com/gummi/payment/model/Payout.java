package com.gummi.payment.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Money Gummi owes a Professional or host after releasing a payment, until it's sent to them. */
@Entity
@Table(name = "payouts", uniqueConstraints = @UniqueConstraint(columnNames = "paymentId"))
public class Payout {

    public enum Status { OWED, SENT }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID paymentId;

    @Column(nullable = false)
    private UUID payeeId;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status = Status.OWED;

    /** The mobile money or bank reference, recorded by whoever sent it. */
    @Column(length = 120)
    private String reference;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant sentAt;

    protected Payout() {
    }

    public Payout(Payment payment) {
        this.paymentId = payment.getId();
        this.payeeId = payment.getPayeeId();
        this.title = payment.getTitle();
        this.amountMinor = payment.getPayeeMinor();
        this.currency = payment.getCurrency();
    }

    public void sent(String reference) {
        this.status = Status.SENT;
        this.reference = reference;
        this.sentAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getPaymentId() { return paymentId; }
    public UUID getPayeeId() { return payeeId; }
    public String getTitle() { return title; }
    public long getAmountMinor() { return amountMinor; }
    public String getCurrency() { return currency; }
    public Status getStatus() { return status; }
    public String getReference() { return reference; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSentAt() { return sentAt; }
}
