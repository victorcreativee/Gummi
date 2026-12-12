package com.gummi.payment.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Where a Professional or host wants to be paid. Private to them and to Gummi's admins. */
@Entity
@Table(name = "payout_methods")
public class PayoutMethod {

    @Id
    private UUID userId;

    /** Mobile money network as Flutterwave names it for Rwanda: MTN or MPS. */
    @Column(nullable = false, length = 10)
    private String network;

    /** With the country code, as Flutterwave expects: 250788123456. */
    @Column(nullable = false, length = 20)
    private String phone;

    @Column(nullable = false, length = 120)
    private String accountName;

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    protected PayoutMethod() {
    }

    public PayoutMethod(UUID userId) {
        this.userId = userId;
    }

    public void set(String network, String phone, String accountName) {
        this.network = network;
        this.phone = phone;
        this.accountName = accountName;
        this.updatedAt = Instant.now();
    }

    public UUID getUserId() { return userId; }
    public String getNetwork() { return network; }
    public String getPhone() { return phone; }
    public String getAccountName() { return accountName; }
    public Instant getUpdatedAt() { return updatedAt; }
}
