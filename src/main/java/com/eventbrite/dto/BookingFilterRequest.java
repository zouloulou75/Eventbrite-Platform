package com.eventbrite.dto;

import java.time.LocalDateTime;

public record BookingFilterRequest(
        String status,
        LocalDateTime dateFrom,
        LocalDateTime dateTo,
        Long eventId,
        String sortBy,
        String sortDirection
) {
    public BookingFilterRequest {
        sortBy = sortBy == null || sortBy.isBlank() ? "bookingDate" : sortBy;
        sortDirection = sortDirection == null || sortDirection.isBlank() ? "DESC" : sortDirection;
    }
}
