package com.gummi.opportunity.dto;

import com.gummi.opportunity.model.Application;
import com.gummi.opportunity.model.Opportunity;

/** An application with enough of its opportunity to list it. */
public record MyApplication(Application application, String opportunityTitle, String posterName, String type) {

    public static MyApplication of(Application application, Opportunity opportunity) {
        return new MyApplication(application, opportunity.getTitle(), opportunity.getPosterName(), opportunity.getType().name());
    }
}
