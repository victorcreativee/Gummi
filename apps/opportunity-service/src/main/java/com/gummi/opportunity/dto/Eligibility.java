package com.gummi.opportunity.dto;

import java.util.List;

/** Whether someone's trust unlocks an opportunity, and what's missing if not. */
public record Eligibility(boolean eligible, List<String> missing, TrustSnapshot trust) {
}
