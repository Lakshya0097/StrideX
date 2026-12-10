package com.stridex.dto;

import java.util.List;

public record PredictionResponse(
        double riegelExponent,
        long predicted5kSeconds,
        String predicted5kFormatted,
        long predicted10kSeconds,
        String predicted10kFormatted,
        long predictedHalfMarathonSeconds,
        String predictedHalfMarathonFormatted,
        List<PaceZoneDto> trainingPaceZones,
        String basisLabel
) {
    public PredictionResponse(
            double riegelExponent,
            long predicted5kSeconds,
            String predicted5kFormatted,
            long predicted10kSeconds,
            String predicted10kFormatted,
            long predictedHalfMarathonSeconds,
            String predictedHalfMarathonFormatted,
            List<PaceZoneDto> trainingPaceZones) {
        this(
                riegelExponent,
                predicted5kSeconds,
                predicted5kFormatted,
                predicted10kSeconds,
                predicted10kFormatted,
                predictedHalfMarathonSeconds,
                predictedHalfMarathonFormatted,
                trainingPaceZones,
                "this run"
        );
    }
}
