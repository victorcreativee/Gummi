package com.gummi.opportunity.repository;

import com.gummi.opportunity.model.RequestMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RequestMessageRepository extends JpaRepository<RequestMessage, UUID> {

    List<RequestMessage> findByRequestIdOrderByCreatedAtAsc(UUID requestId);
}
