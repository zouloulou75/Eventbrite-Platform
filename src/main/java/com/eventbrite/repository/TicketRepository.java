package com.eventbrite.repository;

import com.eventbrite.entity.Ticket;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @EntityGraph(attributePaths = {"event"})
    List<Ticket> findByEventId(Long eventId);

    @EntityGraph(attributePaths = {"event"})
    List<Ticket> findByEventIdAndIsActiveTrue(Long eventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"event"})
    @Query("SELECT t FROM Ticket t WHERE t.id = :id")
    Optional<Ticket> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT COALESCE(SUM(t.quantitySold), 0) FROM Ticket t WHERE t.event.id = :eventId")
    Integer getTotalSoldByEventId(@Param("eventId") Long eventId);

    @Query("SELECT COALESCE(SUM(t.quantityAvailable), 0) FROM Ticket t WHERE t.event.id = :eventId")
    Integer getTotalAvailableByEventId(@Param("eventId") Long eventId);
}
