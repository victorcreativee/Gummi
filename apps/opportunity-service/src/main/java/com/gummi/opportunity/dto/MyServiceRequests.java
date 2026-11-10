package com.gummi.opportunity.dto;

import com.gummi.opportunity.model.ServiceRequest;

import java.util.List;

/** Requests someone has made, and requests made of their services. */
public record MyServiceRequests(List<ServiceRequest> asked, List<ServiceRequest> received) {
}
