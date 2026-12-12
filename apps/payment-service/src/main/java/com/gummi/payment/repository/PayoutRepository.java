package com.gummi.payment.repository;

import com.gummi.payment.model.Payout;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PayoutRepository extends JpaRepository<Payout, UUID> {

    List<Payout> findByPayeeIdOrderByCreatedAtDesc(UUID payeeId);

    List<Payout> findTop200ByOrderByStatusAscCreatedAtAsc();
}
