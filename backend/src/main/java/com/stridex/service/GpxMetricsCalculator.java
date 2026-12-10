package com.stridex.service;

import com.stridex.dto.RoutePointDto;
import com.stridex.exception.InvalidGpxException;
import com.stridex.model.GpxMetrics;
import com.stridex.model.ParsedGpx;
import com.stridex.model.TrackPoint;
import com.stridex.util.HaversineCalculator;
import com.stridex.util.PaceUtils;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class GpxMetricsCalculator {

    public static final int MAX_ROUTE_POINTS = 500;

    public GpxMetrics computeMetrics(ParsedGpx parsedGpx) {
        List<TrackPoint> points = parsedGpx.trackPoints();
        if (points == null || points.size() < 2) {
            throw new InvalidGpxException("At least 2 trackpoints are required to compute metrics");
        }

        double[] cumulativeDistances = new double[points.size()];
        double totalDistanceMeters = 0.0;
        double elevationGainMeters = 0.0;

        for (int i = 1; i < points.size(); i++) {
            TrackPoint prev = points.get(i - 1);
            TrackPoint curr = points.get(i);

            totalDistanceMeters += HaversineCalculator.distanceMeters(
                    prev.latitude(), prev.longitude(),
                    curr.latitude(), curr.longitude()
            );
            cumulativeDistances[i] = roundTwoDecimals(totalDistanceMeters);

            if (prev.elevationMeters() != null && curr.elevationMeters() != null) {
                double deltaEle = curr.elevationMeters() - prev.elevationMeters();
                if (deltaEle > 0) {
                    elevationGainMeters += deltaEle;
                }
            }
        }

        long durationSeconds = Duration.between(
                points.getFirst().timestamp(),
                points.getLast().timestamp()
        ).getSeconds();

        if (totalDistanceMeters <= 0.0) {
            throw new InvalidGpxException("GPX track has zero total distance");
        }
        if (durationSeconds <= 0) {
            throw new InvalidGpxException("GPX track must have a positive duration between start and finish");
        }

        double avgPaceSecondsPerKm = PaceUtils.computeAveragePaceSecondsPerKm(totalDistanceMeters, durationSeconds);
        List<RoutePointDto> downsampledRoute = downsampleRoutePoints(points, cumulativeDistances, MAX_ROUTE_POINTS);

        return new GpxMetrics(
                parsedGpx.trackName(),
                parsedGpx.startedAt(),
                points.size(),
                roundTwoDecimals(totalDistanceMeters),
                durationSeconds,
                roundTwoDecimals(avgPaceSecondsPerKm),
                roundTwoDecimals(elevationGainMeters),
                downsampledRoute
        );
    }

    List<RoutePointDto> downsampleRoutePoints(
            List<TrackPoint> points,
            double[] cumulativeDistances,
            int maxPoints) {
        int total = points.size();
        if (total <= maxPoints) {
            List<RoutePointDto> all = new ArrayList<>(total);
            for (int i = 0; i < total; i++) {
                all.add(toRoutePoint(points.get(i), cumulativeDistances[i]));
            }
            return List.copyOf(all);
        }

        int targetCount = Math.max(2, maxPoints);
        List<RoutePointDto> sampled = new ArrayList<>(targetCount);
        double step = (double) (total - 1) / (targetCount - 1);
        int lastSelectedIndex = -1;

        for (int i = 0; i < targetCount; i++) {
            int index = (i == targetCount - 1) ? total - 1 : (int) Math.round(i * step);
            if (index > lastSelectedIndex) {
                sampled.add(toRoutePoint(points.get(index), cumulativeDistances[index]));
                lastSelectedIndex = index;
            }
        }
        return List.copyOf(sampled);
    }

    private RoutePointDto toRoutePoint(TrackPoint point, double cumulativeDistanceMeters) {
        Double elevation = point.elevationMeters() != null ? roundTwoDecimals(point.elevationMeters()) : null;
        return new RoutePointDto(point.latitude(), point.longitude(), elevation, cumulativeDistanceMeters);
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
