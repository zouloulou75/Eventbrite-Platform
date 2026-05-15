package com.eventbrite.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventFilterRequest(
        String keyword,
        String category,
        String city,
        LocalDateTime startDateFrom,
        LocalDateTime startDateTo,
        String status,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Boolean isPublic,
        String sortBy,
        String sortDirection
) {
    public EventFilterRequest {
        sortBy = sortBy == null || sortBy.isBlank() ? "startDate" : sortBy;
        sortDirection = sortDirection == null || sortDirection.isBlank() ? "ASC" : sortDirection;
    }
}
