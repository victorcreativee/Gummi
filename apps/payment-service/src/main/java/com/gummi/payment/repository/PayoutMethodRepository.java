package com.gummi.payment.repository;

import com.gummi.payment.model.PayoutMethod;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PayoutMethodRepository extends JpaRepository<PayoutMethod, UUID> {
}
