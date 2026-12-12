package com.gummi.learning.repository;

import com.gummi.learning.model.SessionNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SessionNoteRepository extends JpaRepository<SessionNote, UUID> {
}
