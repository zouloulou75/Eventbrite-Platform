package com.eventbrite.repository;

import com.eventbrite.entity.Organizer;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizerRepository extends JpaRepository<Organizer, Long> {

    @EntityGraph(attributePaths = {"events"})
    Optional<Organizer> findByUserId(Long userId);
}
