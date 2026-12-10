package dio.budgeting.infrastructure.http;

import dio.budgeting.infrastructure.http.filter.FixedWindowRateLimiter;
import dio.budgeting.infrastructure.http.filter.FixedWindowRateLimiter.Decision;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class FixedWindowRateLimiterTest {

    private final AtomicLong now = new AtomicLong(1_000_000);
    private final FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(60_000, now::get);

    @Test
    void allowsUpToTheLimitThenBlocksWithRetryAfter() {
        assertThat(limiter.tryAcquire("ip", 3).allowed()).isTrue();
        assertThat(limiter.tryAcquire("ip", 3).allowed()).isTrue();
        Decision third = limiter.tryAcquire("ip", 3);
        assertThat(third.allowed()).isTrue();
        assertThat(third.remaining()).isZero();

        now.addAndGet(10_000);
        Decision blocked = limiter.tryAcquire("ip", 3);
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.retryAfterSeconds()).isBetween(49L, 51L);
    }

    @Test
    void windowResetsAfterOneMinute() {
        for (int i = 0; i < 4; i++) {
            limiter.tryAcquire("ip", 3);
        }
        assertThat(limiter.tryAcquire("ip", 3).allowed()).isFalse();

        now.addAndGet(60_000);

        assertThat(limiter.tryAcquire("ip", 3).allowed()).isTrue();
    }

    @Test
    void clientsAreIndependent() {
        limiter.tryAcquire("a", 1);
        assertThat(limiter.tryAcquire("a", 1).allowed()).isFalse();
        assertThat(limiter.tryAcquire("b", 1).allowed()).isTrue();
    }
}
