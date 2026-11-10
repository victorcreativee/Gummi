package com.gummi.opportunity.repository;

import com.gummi.opportunity.model.ServiceRequest;
import com.gummi.opportunity.model.ServiceRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, UUID> {

    List<ServiceRequest> findByClientIdOrderByUpdatedAtDesc(UUID clientId);

    List<ServiceRequest> findByOwnerIdOrderByUpdatedAtDesc(UUID ownerId);

    List<ServiceRequest> findByServiceIdAndStatusOrderByUpdatedAtDesc(UUID serviceId, ServiceRequestStatus status);

    List<ServiceRequest> findByServiceIdInAndStatus(Collection<UUID> serviceIds, ServiceRequestStatus status);

    boolean existsByServiceIdAndClientIdAndStatusIn(UUID serviceId, UUID clientId, Collection<ServiceRequestStatus> statuses);
}
