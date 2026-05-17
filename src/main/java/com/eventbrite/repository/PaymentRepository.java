package com.eventbrite.repository;

import com.eventbrite.entity.Payment;
import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @EntityGraph(attributePaths = {"booking", "booking.user", "booking.ticket", "booking.ticket.event"})
    Optional<Payment> findByBookingId(Long bookingId);

    @EntityGraph(attributePaths = {"booking", "booking.user", "booking.ticket", "booking.ticket.event"})
    Optional<Payment> findByTransactionId(String transactionId);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            JOIN p.booking b
            WHERE b.ticket.event.id = :eventId
              AND p.status = 'COMPLETED'
              AND b.status = 'CONFIRMED'
            """)
    BigDecimal getTotalRevenueByEventId(@Param("eventId") Long eventId);
}
