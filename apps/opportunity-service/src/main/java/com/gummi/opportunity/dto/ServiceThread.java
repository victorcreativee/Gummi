package com.gummi.opportunity.dto;

import com.gummi.opportunity.model.RequestMessage;
import com.gummi.opportunity.model.ServiceRequest;

import java.util.List;

/** A request and its private conversation, for the two people in it. */
public record ServiceThread(ServiceRequest request, List<RequestMessage> messages) {
}
