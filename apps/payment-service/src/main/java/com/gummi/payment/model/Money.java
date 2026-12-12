package com.gummi.payment.model;

/** The currencies Gummi takes, and the rules that keep its share the same everywhere. */
public final class Money {

    /** Within the 10–15% range set out in the revenue model, for services and seats alike. */
    public static final int PLATFORM_FEE_PERCENT = 12;

    private Money() {
    }

    /** Cents for dollars; francs have no smaller unit. */
    public static int minorUnits(String currency) {
        return "RWF".equals(currency) ? 1 : 100;
    }

    public static long fee(int amount, String currency) {
        return Math.round(amount * (double) minorUnits(currency) * PLATFORM_FEE_PERCENT / 100);
    }

    public static boolean supported(String currency) {
        return "USD".equals(currency) || "RWF".equals(currency);
    }
}
