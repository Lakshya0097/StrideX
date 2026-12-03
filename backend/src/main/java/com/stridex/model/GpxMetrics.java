package com.stridex.model;

import java.time.Instant;

public record GpxMetrics(
        String trackName,
        Instant activityDate,
        int trackPointCount,
        double distanceMeters,
        long durationSeconds,
        double averagePaceSecondsPerKm,
        double elevationGainMeters
) {
}
