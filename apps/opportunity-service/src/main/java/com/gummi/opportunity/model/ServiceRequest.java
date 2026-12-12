package com.gummi.opportunity.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Someone asking a Professional to do their service, and how it went. */
@Entity
@Table(name = "service_requests")
public class ServiceRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID serviceId;

    @Column(nullable = false, length = 120)
    private String serviceTitle;

    @Column(name = "price_usd", nullable = false)
    private int price;

    /** USD or RWF, chosen by whoever offers the work. */
    @Column(nullable = false, length = 3, columnDefinition = "varchar(3) default 'USD'")
    private String currency = "USD";

    /** Where the buyer's payment stands: held by Gummi until they confirm the work, then released. */
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20) default 'UNPAID'")
    private String payment = "UNPAID";

    @Column(nullable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 120)
    private String ownerName;

    @Column(nullable = false)
    private UUID clientId;

    @Column(nullable = false, length = 120)
    private String clientName;

    @Column(nullable = false, length = 1500)
    private String brief;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ServiceRequestStatus status = ServiceRequestStatus.REQUESTED;

    @Column(length = 500)
    private String deliveryLink;

    private Integer rating;

    @Column(length = 800)
    private String review;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    protected ServiceRequest() {
    }

    public ServiceRequest(ServiceOffer service, UUID clientId, String clientName, String brief) {
        this.serviceId = service.getId();
        this.serviceTitle = service.getTitle();
        this.price = service.getPrice();
        this.currency = service.getCurrency();
        this.ownerId = service.getOwnerId();
        this.ownerName = service.getOwnerName();
        this.clientId = clientId;
        this.clientName = clientName;
        this.brief = brief.trim();
    }

    public void moveTo(ServiceRequestStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public void deliver(String link) {
        this.deliveryLink = link;
        moveTo(ServiceRequestStatus.DELIVERED);
    }

    public void rate(int rating, String review) {
        this.rating = rating;
        this.review = review;
        this.updatedAt = Instant.now();
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public boolean involves(UUID userId) {
        return ownerId.equals(userId) || clientId.equals(userId);
    }

    public UUID getId() {
        return id;
    }

    public UUID getServiceId() {
        return serviceId;
    }

    public String getServiceTitle() {
        return serviceTitle;
    }

    public int getPrice() {
        return price;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public UUID getClientId() {
        return clientId;
    }

    public String getClientName() {
        return clientName;
    }

    public String getBrief() {
        return brief;
    }

    public ServiceRequestStatus getStatus() {
        return status;
    }

    public String getCurrency() {
        return currency;
    }

    public String getPayment() {
        return payment;
    }

    public void setPayment(String payment) {
        this.payment = payment;
        this.updatedAt = Instant.now();
    }

    public String getDeliveryLink() {
        return deliveryLink;
    }

    public Integer getRating() {
        return rating;
    }

    public String getReview() {
        return review;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
