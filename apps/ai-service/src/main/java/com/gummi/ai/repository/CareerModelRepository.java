package com.gummi.ai.repository;

import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.CareerModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CareerModelRepository extends JpaRepository<CareerModel, CareerCategory> {
}
