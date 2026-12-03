package com.stridex.model;

import java.time.Instant;
import java.util.List;

public record ParsedGpx(
        String trackName,
        List<TrackPoint> trackPoints,
        Instant startedAt
) {
}
