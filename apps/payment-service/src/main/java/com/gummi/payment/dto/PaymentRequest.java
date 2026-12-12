package com.gummi.payment.dto;

import com.gummi.payment.model.Payment;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** The gateway fills the actor, including their email, from the login token. */
public record PaymentRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        String actorEmail,
        Payment.Purpose purpose,
        UUID purposeId,
        String txRef,
        String transactionId,
        @Size(max = 10) String network,
        @Size(max = 20) String phone,
        @Size(max = 120) String accountName
) {
}
