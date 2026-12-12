package com.gummi.payment.provider;

import com.gummi.payment.model.Payment;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * For running Gummi on your own computer without Flutterwave keys. Its checkout is a Gummi page
 * that says no money moves. It can never be used when real keys are set, or unless test mode is on.
 */
public class TestProvider implements PaymentProvider {

    private final String webUrl;
    private final Set<String> paid = ConcurrentHashMap.newKeySet();

    public TestProvider(String webUrl) {
        this.webUrl = webUrl;
    }

    @Override
    public String name() {
        return "test";
    }

    @Override
    public Checkout checkout(Payment payment, String email, String name, String redirectUrl) {
        return new Checkout(webUrl + "/payments/test-checkout?tx_ref=" + payment.getTxRef(), null);
    }

    /** Called by the test checkout page when the person presses Pay. */
    public void markPaid(String txRef) {
        paid.add(txRef);
    }

    @Override
    public Verified verify(String providerTxId, String txRef) {
        return new Verified(paid.contains(txRef), txRef, "test-" + txRef, Double.MAX_VALUE, null);
    }

    @Override
    public String refund(Payment payment) {
        return null; // Nothing to give back: no money moved.
    }
}
