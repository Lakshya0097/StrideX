package com.stridex.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class PaceUtilsTest {

    @Test
    void computesFiveMinutesPerKmFor5kIn25Minutes() {
        double pace = PaceUtils.computeAveragePaceSecondsPerKm(5_000.0, 1_500L);
        assertThat(pace).isCloseTo(300.0, within(0.01));
        assertThat(PaceUtils.formatPacePerKm(pace)).isEqualTo("5:00 /km");
    }

    @Test
    void formatsPaceAndDurationCorrectly() {
        assertThat(PaceUtils.formatPacePerKm(275.4)).isEqualTo("4:35 /km");
        assertThat(PaceUtils.formatDuration(1500)).isEqualTo("25:00");
        assertThat(PaceUtils.formatDuration(3665)).isEqualTo("1:01:05");
    }

    @Test
    void rejectsNonPositiveDistanceOrDuration() {
        assertThatThrownBy(() -> PaceUtils.computeAveragePaceSecondsPerKm(0.0, 600))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PaceUtils.computeAveragePaceSecondsPerKm(1000.0, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
