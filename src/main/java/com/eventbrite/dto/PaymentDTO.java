package com.eventbrite.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentDTO(
        Long id,
        BigDecimal amount,
        String currency,
        String paymentMethod,
        String status,
        String transactionId,
        LocalDateTime createdAt,
        LocalDateTime completedAt
) {
}
