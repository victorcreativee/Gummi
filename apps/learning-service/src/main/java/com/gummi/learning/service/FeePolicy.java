package com.gummi.learning.service;

/** GUMMI keeps a small cut of each paid seat; the host keeps the rest. */
public final class FeePolicy {

    /** Within the 10–15% range set out in the revenue model. */
    public static final int PLATFORM_FEE_PERCENT = 12;

    public static final int MAX_PRICE_USD = 10;

    private FeePolicy() {
    }

    public static int platformFeeCents(int priceUsd) {
        return Math.round(priceUsd * 100 * PLATFORM_FEE_PERCENT / 100f);
    }

    public static int hostEarningsCents(int priceUsd) {
        return priceUsd * 100 - platformFeeCents(priceUsd);
    }
}
