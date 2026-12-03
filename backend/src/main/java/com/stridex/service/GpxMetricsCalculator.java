package com.stridex.service;

import com.stridex.exception.InvalidGpxException;
import com.stridex.model.GpxMetrics;
import com.stridex.model.ParsedGpx;
import com.stridex.model.TrackPoint;
import com.stridex.util.HaversineCalculator;
import com.stridex.util.PaceUtils;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
public class GpxMetricsCalculator {

    public GpxMetrics computeMetrics(ParsedGpx parsedGpx) {
        List<TrackPoint> points = parsedGpx.trackPoints();
        if (points == null || points.size() < 2) {
            throw new InvalidGpxException("At least 2 trackpoints are required to compute metrics");
        }

        double totalDistanceMeters = 0.0;
        double elevationGainMeters = 0.0;

        for (int i = 1; i < points.size(); i++) {
            TrackPoint prev = points.get(i - 1);
            TrackPoint curr = points.get(i);

            totalDistanceMeters += HaversineCalculator.distanceMeters(
                    prev.latitude(), prev.longitude(),
                    curr.latitude(), curr.longitude()
            );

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

        return new GpxMetrics(
                parsedGpx.trackName(),
                parsedGpx.startedAt(),
                points.size(),
                roundTwoDecimals(totalDistanceMeters),
                durationSeconds,
                roundTwoDecimals(avgPaceSecondsPerKm),
                roundTwoDecimals(elevationGainMeters)
        );
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
