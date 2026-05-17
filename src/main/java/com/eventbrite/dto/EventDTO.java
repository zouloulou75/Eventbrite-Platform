package com.eventbrite.dto;

import java.time.LocalDateTime;
import java.util.Set;

public record EventDTO(
        Long id,
        String title,
        String description,
        String location,
        String address,
        String city,
        LocalDateTime startDate,
        LocalDateTime endDate,
        String category,
        String status,
        String imageUrl,
        Integer maxCapacity,
        boolean isPublic,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        OrganizerDTO organizer,
        Set<TicketDTO> tickets,
        Integer totalTicketsSold,
        Integer totalTicketsAvailable
) {
}
