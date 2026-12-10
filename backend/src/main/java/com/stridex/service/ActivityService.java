package com.stridex.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stridex.dto.ActivityResponse;
import com.stridex.dto.PagedResponse;
import com.stridex.dto.PredictionResponse;
import com.stridex.dto.RoutePointDto;
import com.stridex.entity.Activity;
import com.stridex.entity.Athlete;
import com.stridex.entity.Prediction;
import com.stridex.exception.ResourceNotFoundException;
import com.stridex.model.GpxMetrics;
import com.stridex.model.ParsedGpx;
import com.stridex.repository.ActivityRepository;
import com.stridex.repository.AthleteRepository;
import com.stridex.util.PaceUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

@Service
public class ActivityService {

    private static final Logger log = LoggerFactory.getLogger(ActivityService.class);
    private static final TypeReference<List<RoutePointDto>> ROUTE_POINTS_TYPE = new TypeReference<>() {};
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "activityDate",
            "createdAt",
            "distanceMeters",
            "durationSeconds",
            "averagePaceSecondsPerKm",
            "elevationGainMeters",
            "title"
    );

    private final AthleteRepository athleteRepository;
    private final ActivityRepository activityRepository;
    private final GpxParserService gpxParserService;
    private final GpxMetricsCalculator gpxMetricsCalculator;
    private final RiegelPredictionService riegelPredictionService;
    private final ObjectMapper objectMapper;

    public ActivityService(
            AthleteRepository athleteRepository,
            ActivityRepository activityRepository,
            GpxParserService gpxParserService,
            GpxMetricsCalculator gpxMetricsCalculator,
            RiegelPredictionService riegelPredictionService) {
        this(
                athleteRepository,
                activityRepository,
                gpxParserService,
                gpxMetricsCalculator,
                riegelPredictionService,
                new ObjectMapper()
        );
    }

    @Autowired
    public ActivityService(
            AthleteRepository athleteRepository,
            ActivityRepository activityRepository,
            GpxParserService gpxParserService,
            GpxMetricsCalculator gpxMetricsCalculator,
            RiegelPredictionService riegelPredictionService,
            ObjectMapper objectMapper) {
        this.athleteRepository = athleteRepository;
        this.activityRepository = activityRepository;
        this.gpxParserService = gpxParserService;
        this.gpxMetricsCalculator = gpxMetricsCalculator;
        this.riegelPredictionService = riegelPredictionService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ActivityResponse uploadAndAnalyze(String athleteEmail, MultipartFile file, String customTitle) {
        Athlete athlete = findAthleteByEmail(athleteEmail);

        ParsedGpx parsed = gpxParserService.parse(file);
        GpxMetrics metrics = gpxMetricsCalculator.computeMetrics(parsed);
        Prediction prediction = riegelPredictionService.buildPredictionEntity(
                metrics.distanceMeters(),
                metrics.durationSeconds()
        );

        Activity activity = new Activity();
        activity.setAthlete(athlete);
        activity.setTitle(resolveTitle(customTitle, metrics.trackName(), file.getOriginalFilename()));
        activity.setSourceFilename(file.getOriginalFilename());
        activity.setActivityDate(metrics.activityDate());
        activity.setTrackPointCount(metrics.trackPointCount());
        activity.setDistanceMeters(metrics.distanceMeters());
        activity.setDurationSeconds(metrics.durationSeconds());
        activity.setAveragePaceSecondsPerKm(metrics.averagePaceSecondsPerKm());
        activity.setElevationGainMeters(metrics.elevationGainMeters());
        activity.setRoutePointsJson(serializeRoutePoints(metrics.routePoints()));
        activity.attachPrediction(prediction);

        Activity saved = activityRepository.save(activity);
        log.info(
                "Saved activity id={} athleteId={} distanceMeters={} durationSeconds={}",
                saved.getId(), athlete.getId(), saved.getDistanceMeters(), saved.getDurationSeconds()
        );
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ActivityResponse> listActivities(String athleteEmail, Pageable pageable) {
        Athlete athlete = findAthleteByEmail(athleteEmail);
        Pageable sanitized = sanitizePageable(pageable);
        Page<Activity> page = activityRepository.findByAthleteId(athlete.getId(), sanitized);

        return new PagedResponse<>(
                page.getContent().stream().map(this::toResponse).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    @Transactional(readOnly = true)
    public ActivityResponse getActivity(String athleteEmail, Long activityId) {
        Athlete athlete = findAthleteByEmail(athleteEmail);
        Activity activity = activityRepository.findByIdAndAthleteId(activityId, athlete.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found with id: " + activityId));
        return toResponse(activity);
    }

    @Transactional
    public void deleteActivity(String athleteEmail, Long activityId) {
        Athlete athlete = findAthleteByEmail(athleteEmail);
        Activity activity = activityRepository.findByIdAndAthleteId(activityId, athlete.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found with id: " + activityId));
        activityRepository.delete(activity);
        log.info("Deleted activity id={} athleteId={}", activityId, athlete.getId());
    }

    private Athlete findAthleteByEmail(String email) {
        return athleteRepository.findByEmail(email.toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Athlete not found"));
    }

    private Pageable sanitizePageable(Pageable pageable) {
        int page = Math.max(0, pageable.getPageNumber());
        int size = Math.min(Math.max(1, pageable.getPageSize()), 50);

        Sort sort = pageable.getSort();
        if (sort.isUnsorted()) {
            sort = Sort.by(Sort.Direction.DESC, "activityDate");
        } else {
            for (Sort.Order order : sort) {
                if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
                    throw new IllegalArgumentException("Unsupported sort field: " + order.getProperty());
                }
            }
        }
        return PageRequest.of(page, size, sort);
    }

    private String resolveTitle(String customTitle, String gpxTrackName, String filename) {
        if (customTitle != null && !customTitle.isBlank()) {
            return customTitle.trim();
        }
        if (gpxTrackName != null && !gpxTrackName.isBlank()) {
            return gpxTrackName.trim();
        }
        if (filename != null && !filename.isBlank()) {
            return filename.replaceFirst("\\.[^.]+$", "");
        }
        return "Untitled Run";
    }

    private ActivityResponse toResponse(Activity activity) {
        PredictionResponse predictionResponse = activity.getPrediction() != null
                ? riegelPredictionService.toResponse(activity.getPrediction())
                : null;

        double distanceKm = Math.round((activity.getDistanceMeters() / 1000.0) * 100.0) / 100.0;

        return new ActivityResponse(
                activity.getId(),
                activity.getTitle(),
                activity.getSourceFilename(),
                activity.getActivityDate(),
                activity.getTrackPointCount(),
                activity.getDistanceMeters(),
                distanceKm,
                activity.getDurationSeconds(),
                PaceUtils.formatDuration(activity.getDurationSeconds()),
                activity.getAveragePaceSecondsPerKm(),
                PaceUtils.formatPacePerKm(activity.getAveragePaceSecondsPerKm()),
                activity.getElevationGainMeters(),
                deserializeRoutePoints(activity.getRoutePointsJson()),
                predictionResponse,
                activity.getCreatedAt(),
                activity.getUpdatedAt()
        );
    }

    private String serializeRoutePoints(List<RoutePointDto> routePoints) {
        if (routePoints == null || routePoints.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(routePoints);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize route points", ex);
        }
    }

    private List<RoutePointDto> deserializeRoutePoints(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, ROUTE_POINTS_TYPE);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to deserialize route points JSON: {}", ex.getMessage());
            return List.of();
        }
    }
}
