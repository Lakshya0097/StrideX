package com.stridex.dto;

import java.time.Instant;
import java.util.List;

public record HistoricalPredictionResponse(
        String basisLabel,
        Long basisActivityId,
        String basisActivityTitle,
        Instant basisActivityDate,
        int activitiesConsidered,
        int historyWindowSize,
        double riegelExponent,
        long predicted5kSeconds,
        String predicted5kFormatted,
        long predicted10kSeconds,
        String predicted10kFormatted,
        long predictedHalfMarathonSeconds,
        String predictedHalfMarathonFormatted,
        List<PaceZoneDto> trainingPaceZones
) {
}
