package com.stridex.security;

import com.stridex.exception.RateLimitExceededException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginRateLimiterTest {

    @Test
    void blocksRequestsBeyondLimitAndResetsAfterWindow() {
        MutableClock clock = new MutableClock(Instant.parse("2026-06-01T10:00:00Z"));
        LoginRateLimiter limiter = new LoginRateLimiter(3, Duration.ofSeconds(60), clock);

        assertThatCode(() -> {
            limiter.checkAndRecordAttempt("198.51.100.10");
            limiter.checkAndRecordAttempt("198.51.100.10");
            limiter.checkAndRecordAttempt("198.51.100.10");
        }).doesNotThrowAnyException();

        assertThatThrownBy(() -> limiter.checkAndRecordAttempt("198.51.100.10"))
                .isInstanceOf(RateLimitExceededException.class);

        // Separate IP still has its own independent allowance
        assertThatCode(() -> limiter.checkAndRecordAttempt("198.51.100.11"))
                .doesNotThrowAnyException();

        // Advance clock past the 60s sliding window
        clock.advance(Duration.ofSeconds(61));
        assertThatCode(() -> limiter.checkAndRecordAttempt("198.51.100.10"))
                .doesNotThrowAnyException();
    }

    private static final class MutableClock extends Clock {
        private Instant instant;

        private MutableClock(Instant initial) {
            this.instant = initial;
        }

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
