package com.eventbrite.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingDTO(
        Long id,
        String bookingReference,
        UserDTO user,
        TicketDTO ticket,
        EventDTO event,
        Integer quantity,
        BigDecimal totalPrice,
        String status,
        LocalDateTime bookingDate,
        String qrCode,
        boolean isCheckedIn,
        LocalDateTime confirmationDate,
        LocalDateTime cancellationDate,
        String cancellationReason,
        LocalDateTime checkInDate,
        PaymentDTO payment
) {
}
