package com.stridex.service;

import com.stridex.dto.HistoricalPredictionResponse;
import com.stridex.dto.PerformanceTrendPointResponse;
import com.stridex.dto.PredictionResponse;
import com.stridex.entity.Activity;
import com.stridex.entity.Athlete;
import com.stridex.entity.Prediction;
import com.stridex.exception.ResourceNotFoundException;
import com.stridex.repository.ActivityRepository;
import com.stridex.repository.AthleteRepository;
import com.stridex.util.PaceUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Computes athlete-level race predictions and performance trends from recent activity history.
 */
@Service
public class PerformanceProfileService {

    public static final double MIN_DISTANCE_METERS = 1_000.0;
    public static final long MIN_DURATION_SECONDS = 300L;
    public static final String HISTORY_BASIS_LABEL = "based on your history";

    private static final Logger log = LoggerFactory.getLogger(PerformanceProfileService.class);

    private final AthleteRepository athleteRepository;
    private final ActivityRepository activityRepository;
    private final RiegelPredictionService riegelPredictionService;
    private final int historySize;

    public PerformanceProfileService(
            AthleteRepository athleteRepository,
            ActivityRepository activityRepository,
            RiegelPredictionService riegelPredictionService,
            @Value("${stridex.prediction.history-size:10}") int historySize) {
        this.athleteRepository = athleteRepository;
        this.activityRepository = activityRepository;
        this.riegelPredictionService = riegelPredictionService;
        this.historySize = Math.max(1, historySize);
    }

    @Transactional(readOnly = true)
    public HistoricalPredictionResponse getHistoricalPredictions(String athleteEmail) {
        Athlete athlete = findAthleteByEmail(athleteEmail);
        List<ScoredActivity> eligible = loadEligibleRecentActivities(athlete.getId());

        if (eligible.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No eligible activities found to compute historical predictions "
                            + "(requires at least 1.0 km and 5 minutes)");
        }

        // Best-of-N picks the fastest equivalent 5K effort (tie-broken by most recent date).
        ScoredActivity best = eligible.stream()
                .min(Comparator.comparingLong(ScoredActivity::equivalent5kSeconds)
                        .thenComparing(s -> s.activity().getActivityDate(), Comparator.reverseOrder()))
                .orElseThrow();

        Activity basis = best.activity();
        Prediction computed = riegelPredictionService.buildPredictionEntity(
                basis.getDistanceMeters(),
                basis.getDurationSeconds()
        );
        PredictionResponse prediction = riegelPredictionService.toResponse(computed);

        log.info(
                "Computed historical predictions for athleteId={} basisActivityId={} eq5kSeconds={} considered={}",
                athlete.getId(), basis.getId(), best.equivalent5kSeconds(), eligible.size()
        );

        return new HistoricalPredictionResponse(
                HISTORY_BASIS_LABEL,
                basis.getId(),
                basis.getTitle(),
                basis.getActivityDate(),
                eligible.size(),
                historySize,
                prediction.riegelExponent(),
                prediction.predicted5kSeconds(),
                prediction.predicted5kFormatted(),
                prediction.predicted10kSeconds(),
                prediction.predicted10kFormatted(),
                prediction.predictedHalfMarathonSeconds(),
                prediction.predictedHalfMarathonFormatted(),
                prediction.trainingPaceZones()
        );
    }

    @Transactional(readOnly = true)
    public List<PerformanceTrendPointResponse> getPerformanceTrend(String athleteEmail) {
        Athlete athlete = findAthleteByEmail(athleteEmail);
        List<ScoredActivity> eligible = loadEligibleRecentActivities(athlete.getId());

        return eligible.stream()
                .sorted(Comparator.comparing((ScoredActivity s) -> s.activity().getActivityDate())
                        .thenComparing(s -> s.activity().getId(), Comparator.nullsLast(Comparator.naturalOrder())))
                .map(s -> {
                    Activity a = s.activity();
                    double distanceKm = Math.round((a.getDistanceMeters() / 1000.0) * 100.0) / 100.0;
                    return new PerformanceTrendPointResponse(
                            a.getId(),
                            a.getTitle(),
                            a.getActivityDate(),
                            distanceKm,
                            a.getDurationSeconds(),
                            s.equivalent5kSeconds(),
                            PaceUtils.formatDuration(s.equivalent5kSeconds())
                    );
                })
                .toList();
    }

    private List<ScoredActivity> loadEligibleRecentActivities(Long athleteId) {
        List<Activity> recent = activityRepository.findByAthleteIdOrderByActivityDateDescIdDesc(
                athleteId,
                PageRequest.of(0, historySize)
        );
        return recent.stream()
                .filter(this::isEligible)
                .map(activity -> new ScoredActivity(
                        activity,
                        riegelPredictionService.predictTimeSeconds(
                                activity.getDistanceMeters(),
                                activity.getDurationSeconds(),
                                RiegelPredictionService.DISTANCE_5K_METERS
                        )
                ))
                .toList();
    }

    private boolean isEligible(Activity activity) {
        return activity.getDistanceMeters() >= MIN_DISTANCE_METERS
                && activity.getDurationSeconds() >= MIN_DURATION_SECONDS;
    }

    private Athlete findAthleteByEmail(String email) {
        return athleteRepository.findByEmail(email.toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Athlete not found"));
    }

    private record ScoredActivity(Activity activity, long equivalent5kSeconds) {
    }
}
