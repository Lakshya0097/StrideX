package com.stridex.dto;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        AthleteResponse athlete
) {
    public AuthResponse(String token, long expiresInMs, AthleteResponse athlete) {
        this(token, "Bearer", expiresInMs, athlete);
    }
}
