package com.eventbrite.dto;

public record OrganizerDTO(
        Long id,
        String organizationName,
        String description,
        String website,
        boolean verified
) {
}
