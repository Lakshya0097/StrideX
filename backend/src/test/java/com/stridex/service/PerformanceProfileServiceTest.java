package com.stridex.service;

import com.stridex.dto.HistoricalPredictionResponse;
import com.stridex.dto.PerformanceTrendPointResponse;
import com.stridex.entity.Activity;
import com.stridex.entity.Athlete;
import com.stridex.exception.ResourceNotFoundException;
import com.stridex.repository.ActivityRepository;
import com.stridex.repository.AthleteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PerformanceProfileServiceTest {

    @Mock
    private AthleteRepository athleteRepository;

    @Mock
    private ActivityRepository activityRepository;

    private RiegelPredictionService riegelPredictionService;
    private PerformanceProfileService performanceProfileService;
    private Athlete athlete;

    @BeforeEach
    void setUp() {
        riegelPredictionService = new RiegelPredictionService();
        performanceProfileService = new PerformanceProfileService(
                athleteRepository,
                activityRepository,
                riegelPredictionService,
                10
        );
        athlete = new Athlete("Lakshya", "lakshya@example.com", "hashed");
        athlete.setId(1L);
    }

    @Test
    void picksFastestEquivalentEffortAsBasisActivity() {
        Activity slow5k = activity(10L, "Easy 5K", "2026-06-05T06:00:00Z", 5_000.0, 1_800L);
        Activity fast10k = activity(11L, "Fast 10K", "2026-06-03T06:00:00Z", 10_000.0, 2_700L);
        Activity moderate8k = activity(12L, "Tempo 8K", "2026-06-01T06:00:00Z", 8_000.0, 2_400L);

        when(athleteRepository.findByEmail("lakshya@example.com")).thenReturn(Optional.of(athlete));
        when(activityRepository.findByAthleteIdOrderByActivityDateDescIdDesc(eq(1L), any(Pageable.class)))
                .thenReturn(List.of(slow5k, fast10k, moderate8k));

        HistoricalPredictionResponse response = performanceProfileService.getHistoricalPredictions("lakshya@example.com");

        assertThat(response.basisLabel()).isEqualTo("based on your history");
        assertThat(response.basisActivityId()).isEqualTo(11L);
        assertThat(response.basisActivityTitle()).isEqualTo("Fast 10K");
        assertThat(response.basisActivityDate()).isEqualTo(Instant.parse("2026-06-03T06:00:00Z"));
        assertThat(response.activitiesConsidered()).isEqualTo(3);
        assertThat(response.historyWindowSize()).isEqualTo(10);
        // 2700 * (5000 / 10000)^1.06 = 1295s
        assertThat(response.predicted5kSeconds()).isEqualTo(1_295L);
        assertThat(response.trainingPaceZones()).hasSize(5);
    }

    @Test
    void ignoresActivitiesBelowMinimumDistanceOrDuration() {
        Activity tooShortDistance = activity(20L, "Sprint 800m", "2026-06-05T06:00:00Z", 800.0, 360L);
        Activity tooShortDuration = activity(21L, "Short 1.2K", "2026-06-04T06:00:00Z", 1_200.0, 240L);
        Activity validRun = activity(22L, "Steady 5K", "2026-06-02T06:00:00Z", 5_000.0, 1_500L);

        when(athleteRepository.findByEmail("lakshya@example.com")).thenReturn(Optional.of(athlete));
        when(activityRepository.findByAthleteIdOrderByActivityDateDescIdDesc(eq(1L), any(Pageable.class)))
                .thenReturn(List.of(tooShortDistance, tooShortDuration, validRun));

        HistoricalPredictionResponse response = performanceProfileService.getHistoricalPredictions("lakshya@example.com");

        assertThat(response.basisActivityId()).isEqualTo(22L);
        assertThat(response.activitiesConsidered()).isEqualTo(1);
        assertThat(response.predicted5kSeconds()).isEqualTo(1_500L);
    }

    @Test
    void handlesEmptyAndOnlyIneligibleHistory() {
        when(athleteRepository.findByEmail("lakshya@example.com")).thenReturn(Optional.of(athlete));
        when(activityRepository.findByAthleteIdOrderByActivityDateDescIdDesc(eq(1L), any(Pageable.class)))
                .thenReturn(List.of());

        assertThatThrownBy(() -> performanceProfileService.getHistoricalPredictions("lakshya@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("No eligible activities");

        assertThat(performanceProfileService.getPerformanceTrend("lakshya@example.com")).isEmpty();

        Activity tooShort = activity(30L, "Warmup", "2026-06-01T06:00:00Z", 600.0, 200L);
        when(activityRepository.findByAthleteIdOrderByActivityDateDescIdDesc(eq(1L), any(Pageable.class)))
                .thenReturn(List.of(tooShort));

        assertThatThrownBy(() -> performanceProfileService.getHistoricalPredictions("lakshya@example.com"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void singleEligibleActivityFallsBackToThatActivity() {
        Activity onlyRun = activity(40L, "Solo Run", "2026-06-01T06:00:00Z", 5_000.0, 1_620L);
        when(athleteRepository.findByEmail("lakshya@example.com")).thenReturn(Optional.of(athlete));
        when(activityRepository.findByAthleteIdOrderByActivityDateDescIdDesc(eq(1L), any(Pageable.class)))
                .thenReturn(List.of(onlyRun));

        HistoricalPredictionResponse response = performanceProfileService.getHistoricalPredictions("lakshya@example.com");

        assertThat(response.basisActivityId()).isEqualTo(40L);
        assertThat(response.activitiesConsidered()).isEqualTo(1);
        assertThat(response.predicted5kSeconds()).isEqualTo(1_620L);
    }

    @Test
    void respectsHistorySizeLimitAndOrdersTrendChronologically() {
        PerformanceProfileService windowOfTwo = new PerformanceProfileService(
                athleteRepository,
                activityRepository,
                riegelPredictionService,
                2
        );

        Activity newer = activity(51L, "Recent 5K", "2026-06-10T06:00:00Z", 5_000.0, 1_450L);
        Activity older = activity(50L, "Older 5K", "2026-06-01T06:00:00Z", 5_000.0, 1_600L);

        when(athleteRepository.findByEmail("lakshya@example.com")).thenReturn(Optional.of(athlete));
        when(activityRepository.findByAthleteIdOrderByActivityDateDescIdDesc(eq(1L), any(Pageable.class)))
                .thenReturn(List.of(newer, older));

        List<PerformanceTrendPointResponse> trend = windowOfTwo.getPerformanceTrend("lakshya@example.com");

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(activityRepository).findByAthleteIdOrderByActivityDateDescIdDesc(eq(1L), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(2);

        assertThat(trend).extracting(PerformanceTrendPointResponse::activityId).containsExactly(50L, 51L);
        assertThat(trend).extracting(PerformanceTrendPointResponse::equivalent5kSeconds).containsExactly(1_600L, 1_450L);
    }

    private Activity activity(Long id, String title, String isoDate, double distanceMeters, long durationSeconds) {
        Activity activity = new Activity();
        activity.setId(id);
        activity.setAthlete(athlete);
        activity.setTitle(title);
        activity.setActivityDate(Instant.parse(isoDate));
        activity.setDistanceMeters(distanceMeters);
        activity.setDurationSeconds(durationSeconds);
        activity.setAveragePaceSecondsPerKm(durationSeconds / (distanceMeters / 1000.0));
        activity.setElevationGainMeters(15.0);
        activity.setTrackPointCount(50);
        return activity;
    }
}
