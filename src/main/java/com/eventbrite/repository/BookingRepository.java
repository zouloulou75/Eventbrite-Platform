package com.eventbrite.repository;

import com.eventbrite.entity.Booking;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = {"user", "ticket", "ticket.event", "ticket.event.organizer", "ticket.event.organizer.user", "payment"})
    Optional<Booking> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"user", "ticket", "ticket.event", "ticket.event.organizer", "ticket.event.organizer.user", "payment"})
    Page<Booking> findByUserId(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "ticket", "ticket.event", "ticket.event.organizer", "ticket.event.organizer.user", "payment"})
    List<Booking> findByTicketEventId(Long eventId);

    @Query("""
            SELECT b
            FROM Booking b
            JOIN FETCH b.user
            JOIN FETCH b.ticket t
            JOIN FETCH t.event e
            JOIN FETCH e.organizer o
            JOIN FETCH o.user
            LEFT JOIN FETCH b.payment
            WHERE b.bookingReference = :reference
            """)
    Optional<Booking> findByBookingReference(@Param("reference") String reference);

    @Query(
            value = """
                    SELECT b
                    FROM Booking b
                    JOIN b.ticket t
                    JOIN t.event e
                    WHERE (:status IS NULL OR b.status = :status)
                      AND (:dateFrom IS NULL OR b.bookingDate >= :dateFrom)
                      AND (:dateTo IS NULL OR b.bookingDate <= :dateTo)
                      AND (:eventId IS NULL OR e.id = :eventId)
                    """,
            countQuery = """
                    SELECT COUNT(b)
                    FROM Booking b
                    JOIN b.ticket t
                    JOIN t.event e
                    WHERE (:status IS NULL OR b.status = :status)
                      AND (:dateFrom IS NULL OR b.bookingDate >= :dateFrom)
                      AND (:dateTo IS NULL OR b.bookingDate <= :dateTo)
                      AND (:eventId IS NULL OR e.id = :eventId)
                    """
    )
    Page<Booking> findWithFilters(
            @Param("status") String status,
            @Param("dateFrom") LocalDateTime dateFrom,
            @Param("dateTo") LocalDateTime dateTo,
            @Param("eventId") Long eventId,
            Pageable pageable
    );

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.ticket.event.id = :eventId AND b.status = 'CONFIRMED'")
    Long countConfirmedByEventId(@Param("eventId") Long eventId);

    @Query("SELECT COALESCE(SUM(b.totalPrice), 0) FROM Booking b WHERE b.ticket.event.id = :eventId AND b.status = 'CONFIRMED'")
    BigDecimal getTotalRevenueByEventId(@Param("eventId") Long eventId);

    @EntityGraph(attributePaths = {"user", "ticket", "ticket.event", "ticket.event.organizer", "ticket.event.organizer.user", "payment"})
    Optional<Booking> findByQrCode(String qrCode);
}
