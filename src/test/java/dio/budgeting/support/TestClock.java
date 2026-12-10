package dio.budgeting.support;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Relógio fixo: quarta-feira, 09/12/2026, 12:00 em São Paulo. */
public final class TestClock {

    public static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    public static final Clock FIXED = Clock.fixed(Instant.parse("2026-12-09T15:00:00Z"), ZONE);
    public static final LocalDate TODAY = LocalDate.of(2026, 12, 9);

    private TestClock() {
    }
}
