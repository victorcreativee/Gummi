package com.gummi.opportunity.repository;

import com.gummi.opportunity.model.ApplicantNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ApplicantNoteRepository extends JpaRepository<ApplicantNote, UUID> {

    List<ApplicantNote> findByApplicationIdIn(Collection<UUID> applicationIds);
}
