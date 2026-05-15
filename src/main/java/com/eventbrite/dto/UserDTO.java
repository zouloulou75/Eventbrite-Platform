package com.eventbrite.dto;

import java.time.LocalDateTime;
import java.util.Set;

public record UserDTO(
        Long id,
        String email,
        String firstName,
        String lastName,
        String phone,
        boolean enabled,
        LocalDateTime createdAt,
        Set<String> roles,
        OrganizerDTO organizer
) {
}
