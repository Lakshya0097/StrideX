package com.stridex.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class HaversineCalculatorTest {

    @Test
    void returnsZeroForIdenticalCoordinates() {
        double distance = HaversineCalculator.distanceMeters(28.6139, 77.2090, 28.6139, 77.2090);
        assertThat(distance).isZero();
    }

    @Test
    void computesKnownDistanceAlongEquator() {
        // 1 degree of longitude at the equator is ~111.195 km for Earth radius 6371 km
        double distance = HaversineCalculator.distanceMeters(0.0, 0.0, 0.0, 1.0);
        assertThat(distance).isCloseTo(111_194.93, within(50.0));
    }

    @Test
    void computesKnownShortRunSegment() {
        // ~111.19 m for 0.001 degree latitude change
        double distance = HaversineCalculator.distanceMeters(12.9716, 77.5946, 12.9726, 77.5946);
        assertThat(distance).isCloseTo(111.19, within(1.0));
    }

    @Test
    void rejectsOutOfRangeLatitudeOrLongitude() {
        assertThatThrownBy(() -> HaversineCalculator.distanceMeters(95.0, 0.0, 0.0, 0.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> HaversineCalculator.distanceMeters(0.0, -181.0, 0.0, 0.0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
