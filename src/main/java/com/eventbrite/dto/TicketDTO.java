package com.eventbrite.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TicketDTO(
        Long id,
        String name,
        String description,
        BigDecimal price,
        Integer quantityTotal,
        Integer quantitySold,
        Integer quantityAvailable,
        LocalDateTime saleStartDate,
        LocalDateTime saleEndDate,
        boolean isActive,
        boolean isAvailable
) {
}
