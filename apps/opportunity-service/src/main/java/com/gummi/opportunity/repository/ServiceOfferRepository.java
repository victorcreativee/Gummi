package com.gummi.opportunity.repository;

import com.gummi.opportunity.model.CareerCategory;
import com.gummi.opportunity.model.ServiceOffer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ServiceOfferRepository extends JpaRepository<ServiceOffer, UUID> {

    List<ServiceOffer> findByActiveTrueOrderByCreatedAtDesc();

    List<ServiceOffer> findByCareerAndActiveTrueOrderByCreatedAtDesc(CareerCategory career);

    List<ServiceOffer> findByOwnerIdOrderByCreatedAtDesc(UUID ownerId);
}
