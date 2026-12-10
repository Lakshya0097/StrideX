package com.stridex.service;

import com.stridex.dto.RoutePointDto;
import com.stridex.model.GpxMetrics;
import com.stridex.model.ParsedGpx;
import com.stridex.model.TrackPoint;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GpxMetricsCalculatorTest {

    private final GpxMetricsCalculator calculator = new GpxMetricsCalculator();

    @Test
    void downsamplesLargeTracksToMax500PointsPreservingEndpointsAndDistance() {
        Instant start = Instant.parse("2026-06-01T06:00:00Z");
        int rawCount = 2_400;
        List<TrackPoint> points = new ArrayList<>(rawCount);
        for (int i = 0; i < rawCount; i++) {
            double lat = 12.9716 + (i * 0.00003);
            double ele = 900.0 + Math.sin(i / 50.0) * 10.0;
            points.add(new TrackPoint(lat, 77.5946, ele, start.plusSeconds(i * 2L)));
        }

        GpxMetrics metrics = calculator.computeMetrics(new ParsedGpx("Long Trail", points, start));

        assertThat(metrics.trackPointCount()).isEqualTo(rawCount);
        assertThat(metrics.routePoints()).hasSize(GpxMetricsCalculator.MAX_ROUTE_POINTS);
        assertThat(metrics.routePoints().getFirst().cumulativeDistanceMeters()).isEqualTo(0.0);
        assertThat(metrics.routePoints().getFirst().latitude()).isEqualTo(points.getFirst().latitude());
        assertThat(metrics.routePoints().getLast().latitude()).isEqualTo(points.getLast().latitude());
        assertThat(metrics.routePoints().getLast().cumulativeDistanceMeters())
                .isEqualTo(metrics.distanceMeters());

        for (int i = 1; i < metrics.routePoints().size(); i++) {
            assertThat(metrics.routePoints().get(i).cumulativeDistanceMeters())
                    .isGreaterThanOrEqualTo(metrics.routePoints().get(i - 1).cumulativeDistanceMeters());
        }
    }

    @Test
    void preservesAllPointsWhenTrackHasFewerThanMaxPoints() {
        Instant start = Instant.parse("2026-06-01T06:00:00Z");
        List<TrackPoint> points = List.of(
                new TrackPoint(12.9716, 77.5946, 900.0, start),
                new TrackPoint(12.9800, 77.5946, 912.5, start.plusSeconds(300)),
                new TrackPoint(12.9900, 77.5946, 908.0, start.plusSeconds(600))
        );

        GpxMetrics metrics = calculator.computeMetrics(new ParsedGpx("Short Loop", points, start));

        assertThat(metrics.routePoints()).hasSize(3);
        assertThat(metrics.elevationGainMeters()).isEqualTo(12.5);
        assertThat(metrics.routePoints().stream().map(RoutePointDto::elevationMeters))
                .containsExactly(900.0, 912.5, 908.0);
    }
}
