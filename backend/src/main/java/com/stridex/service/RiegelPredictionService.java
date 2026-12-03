package com.stridex.service;

import com.stridex.dto.PaceZoneDto;
import com.stridex.dto.PredictionResponse;
import com.stridex.entity.Prediction;
import com.stridex.util.PaceUtils;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Predicts race times using Pete Riegel's fatigue-factor formula:
 * T2 = T1 * (D2 / D1)^1.06
 */
@Service
public class RiegelPredictionService {

    public static final double RIEGEL_EXPONENT = 1.06;
    public static final double DISTANCE_5K_METERS = 5_000.0;
    public static final double DISTANCE_10K_METERS = 10_000.0;
    public static final double DISTANCE_15K_METERS = 15_000.0;
    public static final double DISTANCE_HALF_MARATHON_METERS = 21_097.5;

    public long predictTimeSeconds(double distanceMeters, long durationSeconds, double targetDistanceMeters) {
        if (distanceMeters <= 0) {
            throw new IllegalArgumentException("Reference distance must be greater than 0 meters");
        }
        if (durationSeconds <= 0) {
            throw new IllegalArgumentException("Reference duration must be greater than 0 seconds");
        }
        if (targetDistanceMeters <= 0) {
            throw new IllegalArgumentException("Target distance must be greater than 0 meters");
        }
        double predicted = durationSeconds * Math.pow(targetDistanceMeters / distanceMeters, RIEGEL_EXPONENT);
        return Math.max(1L, Math.round(predicted));
    }

    public Prediction buildPredictionEntity(double distanceMeters, long durationSeconds) {
        long time5k = predictTimeSeconds(distanceMeters, durationSeconds, DISTANCE_5K_METERS);
        long time10k = predictTimeSeconds(distanceMeters, durationSeconds, DISTANCE_10K_METERS);
        long timeHalf = predictTimeSeconds(distanceMeters, durationSeconds, DISTANCE_HALF_MARATHON_METERS);

        // Predicted 15K pace (~60-75 min race effort) serves as a clean threshold pace anchor.
        long time15k = predictTimeSeconds(distanceMeters, durationSeconds, DISTANCE_15K_METERS);
        double thresholdPace = time15k / 15.0;

        Prediction prediction = new Prediction();
        prediction.setRiegelExponent(RIEGEL_EXPONENT);
        prediction.setPredicted5kSeconds(time5k);
        prediction.setPredicted10kSeconds(time10k);
        prediction.setPredictedHalfMarathonSeconds(timeHalf);
        prediction.setEasyPaceSecPerKm(roundTwoDecimals(thresholdPace * 1.25));
        prediction.setMarathonPaceSecPerKm(roundTwoDecimals(thresholdPace * 1.10));
        prediction.setThresholdPaceSecPerKm(roundTwoDecimals(thresholdPace));
        prediction.setIntervalPaceSecPerKm(roundTwoDecimals(thresholdPace * 0.92));
        prediction.setRepetitionPaceSecPerKm(roundTwoDecimals(thresholdPace * 0.85));
        return prediction;
    }

    public PredictionResponse toResponse(Prediction prediction) {
        List<PaceZoneDto> zones = List.of(
                zone("Z1", "Easy / Recovery", "Conversational aerobic base & recovery runs", prediction.getEasyPaceSecPerKm()),
                zone("Z2", "Marathon / Steady", "Sustained aerobic endurance pace", prediction.getMarathonPaceSecPerKm()),
                zone("Z3", "Threshold / Tempo", "Comfortably hard lactate-threshold effort", prediction.getThresholdPaceSecPerKm()),
                zone("Z4", "Interval / VO2 Max", "3-5 minute hard aerobic capacity repeats", prediction.getIntervalPaceSecPerKm()),
                zone("Z5", "Repetition / Speed", "Short fast neuromuscular & economy reps", prediction.getRepetitionPaceSecPerKm())
        );

        return new PredictionResponse(
                prediction.getRiegelExponent(),
                prediction.getPredicted5kSeconds(),
                PaceUtils.formatDuration(prediction.getPredicted5kSeconds()),
                prediction.getPredicted10kSeconds(),
                PaceUtils.formatDuration(prediction.getPredicted10kSeconds()),
                prediction.getPredictedHalfMarathonSeconds(),
                PaceUtils.formatDuration(prediction.getPredictedHalfMarathonSeconds()),
                zones
        );
    }

    private PaceZoneDto zone(String code, String name, String description, double paceSecPerKm) {
        return new PaceZoneDto(
                code,
                name,
                description,
                paceSecPerKm,
                PaceUtils.formatPacePerKm(paceSecPerKm)
        );
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
