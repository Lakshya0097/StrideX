package com.stridex.service;

import com.stridex.dto.ActivityResponse;
import com.stridex.dto.PagedResponse;
import com.stridex.entity.Activity;
import com.stridex.entity.Athlete;
import com.stridex.entity.Prediction;
import com.stridex.exception.ResourceNotFoundException;
import com.stridex.model.GpxMetrics;
import com.stridex.model.ParsedGpx;
import com.stridex.model.TrackPoint;
import com.stridex.repository.ActivityRepository;
import com.stridex.repository.AthleteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;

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
class ActivityServiceTest {

    @Mock
    private AthleteRepository athleteRepository;
    @Mock
    private ActivityRepository activityRepository;
    @Mock
    private GpxParserService gpxParserService;
    @Mock
    private GpxMetricsCalculator gpxMetricsCalculator;

    private RiegelPredictionService riegelPredictionService;
    private ActivityService activityService;

    private Athlete athlete;

    @BeforeEach
    void setUp() {
        riegelPredictionService = new RiegelPredictionService();
        activityService = new ActivityService(
                athleteRepository,
                activityRepository,
                gpxParserService,
                gpxMetricsCalculator,
                riegelPredictionService
        );
        athlete = new Athlete("Lakshya", "lakshya@example.com", "hashed");
        athlete.setId(1L);
    }

    @Test
    void uploadAndAnalyzeSavesActivityAndPredictionTogether() {
        MockMultipartFile file = new MockMultipartFile("file", "park.gpx", "application/gpx+xml", "<gpx/>".getBytes());
        Instant start = Instant.parse("2026-06-01T06:00:00Z");
        ParsedGpx parsed = new ParsedGpx("Park Run", List.of(
                new TrackPoint(12.97, 77.59, 900.0, start),
                new TrackPoint(13.01, 77.59, 920.0, start.plusSeconds(1500))
        ), start);
        GpxMetrics metrics = new GpxMetrics("Park Run", start, 2, 5000.0, 1500L, 300.0, 20.0);

        when(athleteRepository.findByEmail("lakshya@example.com")).thenReturn(Optional.of(athlete));
        when(gpxParserService.parse(file)).thenReturn(parsed);
        when(gpxMetricsCalculator.computeMetrics(parsed)).thenReturn(metrics);
        when(activityRepository.save(any(Activity.class))).thenAnswer(invocation -> {
            Activity saved = invocation.getArgument(0);
            saved.setId(42L);
            return saved;
        });

        ActivityResponse response = activityService.uploadAndAnalyze("lakshya@example.com", file, null);

        ArgumentCaptor<Activity> captor = ArgumentCaptor.forClass(Activity.class);
        verify(activityRepository).save(captor.capture());
        Activity persisted = captor.getValue();
        assertThat(persisted.getPrediction()).isNotNull();
        assertThat(persisted.getPrediction().getActivity()).isSameAs(persisted);
        assertThat(response.id()).isEqualTo(42L);
        assertThat(response.title()).isEqualTo("Park Run");
        assertThat(response.prediction().predicted5kSeconds()).isEqualTo(1500L);
    }

    @Test
    void listActivitiesAppliesDefaultSortWhenUnsorted() {
        Activity activity = new Activity();
        activity.setId(10L);
        activity.setAthlete(athlete);
        activity.setTitle("Evening 5K");
        activity.setActivityDate(Instant.parse("2026-06-01T18:00:00Z"));
        activity.setTrackPointCount(120);
        activity.setDistanceMeters(5000.0);
        activity.setDurationSeconds(1500L);
        activity.setAveragePaceSecondsPerKm(300.0);
        activity.setElevationGainMeters(18.0);
        Prediction prediction = riegelPredictionService.buildPredictionEntity(5000.0, 1500L);
        activity.attachPrediction(prediction);

        when(athleteRepository.findByEmail("lakshya@example.com")).thenReturn(Optional.of(athlete));
        when(activityRepository.findByAthleteId(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(activity)));

        PagedResponse<ActivityResponse> page = activityService.listActivities("lakshya@example.com", PageRequest.of(0, 10));

        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content().getFirst().title()).isEqualTo("Evening 5K");
    }

    @Test
    void rejectsUnsupportedSortPropertyAndMissingActivity() {
        when(athleteRepository.findByEmail("lakshya@example.com")).thenReturn(Optional.of(athlete));

        assertThatThrownBy(() -> activityService.listActivities(
                "lakshya@example.com", PageRequest.of(0, 10, org.springframework.data.domain.Sort.by("nonExistent"))))
                .isInstanceOf(IllegalArgumentException.class);

        when(activityRepository.findByIdAndAthleteId(999L, 1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> activityService.getActivity("lakshya@example.com", 999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
