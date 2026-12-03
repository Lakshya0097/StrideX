package com.stridex.model;

import java.time.Instant;

public record TrackPoint(
        double latitude,
        double longitude,
        Double elevationMeters,
        Instant timestamp
) {
}
