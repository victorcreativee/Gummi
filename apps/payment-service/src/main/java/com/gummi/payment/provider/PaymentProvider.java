package com.gummi.payment.provider;

import com.gummi.payment.model.Payment;

/** Where the money actually moves. Gummi never decides a payment is real without asking the provider. */
public interface PaymentProvider {

    String name();

    /** The page to send the buyer to, and the provider's own id for this checkout if it gives one. */
    Checkout checkout(Payment payment, String email, String name, String redirectUrl);

    /** What the provider says about a payment, looked up by its own id, or by Gummi's reference. */
    Verified verify(String providerId, String txRef);

    /** Gives the money back. Returns a note when the refund isn't instant, or null. */
    String refund(Payment payment);

    record Checkout(String link, String providerRef) {
    }

    record Verified(boolean successful, String txRef, String providerTxId, double amount, String currency) {
    }
}
