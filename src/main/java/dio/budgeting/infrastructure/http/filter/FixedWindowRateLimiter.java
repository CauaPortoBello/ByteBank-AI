package dio.budgeting.infrastructure.http.filter;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** Limitador de janela fixa em memória (suficiente para uma instância; use Redis/gateway em escala). */
public class FixedWindowRateLimiter {

    public record Decision(boolean allowed, int remaining, long retryAfterSeconds) {
    }

    private record Window(long start, int count) {
    }

    private static final int MAX_KEYS = 10_000;

    private final long windowMillis;
    private final LongSupplier clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public FixedWindowRateLimiter(long windowMillis, LongSupplier clock) {
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    public Decision tryAcquire(String key, int limit) {
        long now = clock.getAsLong();
        if (windows.size() > MAX_KEYS) {
            windows.entrySet().removeIf(e -> now - e.getValue().start() >= windowMillis);
        }
        Window window = windows.compute(key, (k, current) ->
                current == null || now - current.start() >= windowMillis
                        ? new Window(now, 1)
                        : new Window(current.start(), current.count() + 1));
        boolean allowed = window.count() <= limit;
        long retryAfter = Math.max(1, (window.start() + windowMillis - now + 999) / 1000);
        return new Decision(allowed, Math.max(0, limit - window.count()), retryAfter);
    }
}
