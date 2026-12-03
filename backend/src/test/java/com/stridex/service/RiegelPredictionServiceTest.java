package com.stridex.service;

import com.stridex.dto.PredictionResponse;
import com.stridex.entity.Prediction;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RiegelPredictionServiceTest {

    private final RiegelPredictionService service = new RiegelPredictionService();

    @Test
    void predictsExpected5k10kAndHalfMarathonTimesFrom5kInput() {
        // 5K in 25:00 (1500s)
        Prediction prediction = service.buildPredictionEntity(5_000.0, 1_500L);

        assertThat(prediction.getPredicted5kSeconds()).isEqualTo(1_500L);
        // 1500 * 2^1.06 = 3127.01 -> 3127s
        assertThat(prediction.getPredicted10kSeconds()).isEqualTo(3_127L);
        // 1500 * (21097.5 / 5000)^1.06 = 6900.28 -> 6900s
        assertThat(prediction.getPredictedHalfMarathonSeconds()).isEqualTo(6_900L);
        assertThat(prediction.getRiegelExponent()).isEqualTo(1.06);
    }

    @Test
    void ordersTrainingPaceZonesFromSlowestEasyToFastestRepetition() {
        Prediction prediction = service.buildPredictionEntity(5_000.0, 1_500L);
        PredictionResponse response = service.toResponse(prediction);

        assertThat(response.trainingPaceZones()).hasSize(5);
        assertThat(prediction.getEasyPaceSecPerKm())
                .isGreaterThan(prediction.getMarathonPaceSecPerKm())
                .isGreaterThan(prediction.getThresholdPaceSecPerKm());
        assertThat(prediction.getThresholdPaceSecPerKm())
                .isGreaterThan(prediction.getIntervalPaceSecPerKm())
                .isGreaterThan(prediction.getRepetitionPaceSecPerKm());
    }

    @Test
    void rejectsNonPositiveInputs() {
        assertThatThrownBy(() -> service.predictTimeSeconds(0.0, 1200L, 5_000.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.predictTimeSeconds(5_000.0, 0L, 5_000.0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
