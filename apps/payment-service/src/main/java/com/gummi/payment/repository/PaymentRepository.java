package com.gummi.payment.repository;

import com.gummi.payment.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByTxRef(String txRef);

    List<Payment> findByPurposeAndPurposeIdAndStatusIn(Payment.Purpose purpose, UUID purposeId, Collection<Payment.Status> statuses);

    List<Payment> findByPayerIdOrderByCreatedAtDesc(UUID payerId);

    List<Payment> findByStatusAndFulfilledFalse(Payment.Status status);

    List<Payment> findByStatusAndPurposeAndReleaseAfterBefore(Payment.Status status, Payment.Purpose purpose, Instant before);

    List<Payment> findByStatusAndCreatedAtBefore(Payment.Status status, Instant before);
}
