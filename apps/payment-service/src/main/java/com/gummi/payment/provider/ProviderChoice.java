package com.gummi.payment.provider;

import java.util.Optional;

/** Which provider this Gummi uses, if any. A plain holder, so "no provider" is a real, injectable answer. */
public record ProviderChoice(Optional<PaymentProvider> provider) {
}
