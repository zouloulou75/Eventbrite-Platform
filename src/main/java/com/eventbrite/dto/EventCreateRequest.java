package com.eventbrite.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.Set;

public record EventCreateRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 5000) String description,
        @NotBlank String location,
        String address,
        String city,
        @NotNull @Future LocalDateTime startDate,
        @NotNull @Future LocalDateTime endDate,
        @NotBlank String category,
        String imageUrl,
        @NotNull @Min(1) Integer maxCapacity,
        Boolean isPublic,
        @NotEmpty Set<@Valid TicketCreateRequest> tickets
) {
}
