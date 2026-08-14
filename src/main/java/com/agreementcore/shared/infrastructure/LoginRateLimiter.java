package com.agreementcore.shared.infrastructure;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding-window lockout keyed by username+IP. A single instance is fine at the current
 * deployment scale (one backend process); a shared store would be needed only if this ever runs
 * as more than one replica.
 */
@Component
public class LoginRateLimiter {
    private static final int MAX_FAILURES = 5;
    private static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);

    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public boolean isBlocked(String key) {
        Attempt attempt = attempts.get(key);
        return attempt != null && attempt.lockedUntil != null && attempt.lockedUntil.isAfter(clock.instant());
    }

    public void recordFailure(String key) {
        attempts.compute(key, (k, existing) -> {
            Attempt attempt = existing == null ? new Attempt() : existing;
            attempt.failureCount++;
            if (attempt.failureCount >= MAX_FAILURES) {
                attempt.lockedUntil = clock.instant().plus(LOCKOUT_DURATION);
                attempt.failureCount = 0;
            }
            return attempt;
        });
    }

    public void recordSuccess(String key) {
        attempts.remove(key);
    }

    private static final class Attempt {
        private int failureCount;
        private Instant lockedUntil;
    }
}
