package com.stridex.model;

import com.stridex.dto.RoutePointDto;

import java.time.Instant;
import java.util.List;

public record GpxMetrics(
        String trackName,
        Instant activityDate,
        int trackPointCount,
        double distanceMeters,
        long durationSeconds,
        double averagePaceSecondsPerKm,
        double elevationGainMeters,
        List<RoutePointDto> routePoints
) {
    public GpxMetrics(
            String trackName,
            Instant activityDate,
            int trackPointCount,
            double distanceMeters,
            long durationSeconds,
            double averagePaceSecondsPerKm,
            double elevationGainMeters) {
        this(
                trackName,
                activityDate,
                trackPointCount,
                distanceMeters,
                durationSeconds,
                averagePaceSecondsPerKm,
                elevationGainMeters,
                List.of()
        );
    }
}
