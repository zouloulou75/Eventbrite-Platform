package com.eventbrite.dto;

import java.math.BigDecimal;

public record BookingStatsDTO(
        Long totalConfirmedBookings,
        BigDecimal totalRevenue
) {
}
