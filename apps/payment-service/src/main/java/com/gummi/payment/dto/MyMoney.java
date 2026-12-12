package com.gummi.payment.dto;

import com.gummi.payment.model.Payment;
import com.gummi.payment.model.Payout;
import com.gummi.payment.model.PayoutMethod;

import java.util.List;

/** What someone has paid, what they're owed, and where it goes. */
public record MyMoney(boolean available, boolean testMode, List<Payment> paid, List<Payout> earned, PayoutMethod payoutMethod) {
}
