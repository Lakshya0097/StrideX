package com.stridex.dto;

import java.time.Instant;

public record AthleteResponse(
        Long id,
        String name,
        String email,
        Instant createdAt
) {
}
