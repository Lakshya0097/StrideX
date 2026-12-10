package com.stridex.dto;

import java.time.Instant;

public record PerformanceTrendPointResponse(
        Long activityId,
        String title,
        Instant activityDate,
        double distanceKm,
        long durationSeconds,
        long equivalent5kSeconds,
        String equivalent5kFormatted
) {
}
