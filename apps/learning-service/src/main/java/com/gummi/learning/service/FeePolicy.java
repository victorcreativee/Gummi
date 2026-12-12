package com.gummi.learning.service;

import java.util.List;

/** GUMMI keeps a small cut of each paid seat; the host keeps the rest. */
public final class FeePolicy {

    /** Within the 10–15% range set out in the revenue model. */
    public static final int PLATFORM_FEE_PERCENT = 12;

    /** Learning stays affordable: never a $300 course. Prices are whole units of each currency. */
    public static final List<String> CURRENCIES = List.of("USD", "RWF");
    public static final int MAX_PRICE_USD = 10;
    public static final int MAX_PRICE_RWF = 15000;

    private FeePolicy() {
    }

    public static int maxPrice(String currency) {
        return "RWF".equals(currency) ? MAX_PRICE_RWF : MAX_PRICE_USD;
    }

    /** Cents for dollars; francs have no smaller unit. */
    public static int minorUnits(String currency) {
        return "RWF".equals(currency) ? 1 : 100;
    }

    public static int platformFeeCents(int price, String currency) {
        return Math.round(price * minorUnits(currency) * PLATFORM_FEE_PERCENT / 100f);
    }

    public static int hostEarningsCents(int price, String currency) {
        return price * minorUnits(currency) - platformFeeCents(price, currency);
    }
}
