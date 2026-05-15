package com.eventbrite.dto;

import java.util.Set;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        Long userId,
        String email,
        String firstName,
        String lastName,
        Set<String> roles
) {
    public AuthResponse(
            String accessToken,
            String refreshToken,
            Long userId,
            String email,
            String firstName,
            String lastName,
            Set<String> roles
    ) {
        this(accessToken, refreshToken, "Bearer", userId, email, firstName, lastName, roles);
    }
}
