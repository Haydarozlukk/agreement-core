package com.agreementcore.shared.infrastructure;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRateLimiterTest {

    @Test
    void locksOutAfterFiveFailuresAndClearsOnSuccess() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        LoginRateLimiter limiter = new LoginRateLimiter(clock);
        String key = "user|127.0.0.1";

        for (int i = 0; i < 4; i++) {
            limiter.recordFailure(key);
            assertThat(limiter.isBlocked(key)).isFalse();
        }
        limiter.recordFailure(key);
        assertThat(limiter.isBlocked(key)).isTrue();

        clock.advance(Duration.ofMinutes(16));
        assertThat(limiter.isBlocked(key)).isFalse();

        limiter.recordSuccess(key);
        assertThat(limiter.isBlocked(key)).isFalse();
    }

    private static final class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant instant) {
            this.instant = instant;
        }

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
