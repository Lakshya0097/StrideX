package com.stridex.dto;

import java.time.Instant;
import java.util.List;

public record ActivityResponse(
        Long id,
        String title,
        String sourceFilename,
        Instant activityDate,
        int trackPointCount,
        double distanceMeters,
        double distanceKm,
        long durationSeconds,
        String durationFormatted,
        double averagePaceSecondsPerKm,
        String averagePaceFormatted,
        double elevationGainMeters,
        List<RoutePointDto> routePoints,
        PredictionResponse prediction,
        Instant createdAt,
        Instant updatedAt
) {
}
