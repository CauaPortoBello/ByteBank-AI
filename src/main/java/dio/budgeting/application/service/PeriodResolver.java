package dio.budgeting.application.service;

import dio.budgeting.domain.exception.DomainValidationException;
import dio.budgeting.domain.model.DateRange;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;

/** Converte presets ("este mês") e datas informadas em {@link DateRange}, usando o relógio da aplicação. */
public class PeriodResolver {

    private final Clock clock;

    public PeriodResolver(Clock clock) {
        this.clock = clock;
    }

    /** Datas explícitas (se houver alguma) têm prioridade sobre o preset. */
    public DateRange resolve(String period, String startDate, String endDate, PeriodPreset defaultPreset) {
        boolean hasStart = startDate != null && !startDate.isBlank();
        boolean hasEnd = endDate != null && !endDate.isBlank();
        if (hasStart || hasEnd) {
            return DateRange.of(hasStart ? parseDate(startDate) : null, hasEnd ? parseDate(endDate) : null);
        }
        PeriodPreset preset = PeriodPreset.parse(period);
        return forPreset(preset == null ? defaultPreset : preset);
    }

    public DateRange resolve(PeriodPreset preset, LocalDate from, LocalDate to, PeriodPreset defaultPreset) {
        if (from != null || to != null) {
            return DateRange.of(from, to);
        }
        return forPreset(preset == null ? defaultPreset : preset);
    }

    public DateRange forPreset(PeriodPreset preset) {
        LocalDate today = LocalDate.now(clock);
        return switch (preset) {
            case TODAY -> DateRange.of(today, today);
            case YESTERDAY -> DateRange.of(today.minusDays(1), today.minusDays(1));
            case THIS_WEEK -> DateRange.of(
                    today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                    today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)));
            case LAST_7_DAYS -> DateRange.of(today.minusDays(6), today);
            case THIS_MONTH -> DateRange.of(today.withDayOfMonth(1), today.with(TemporalAdjusters.lastDayOfMonth()));
            case LAST_MONTH -> {
                LocalDate first = today.minusMonths(1).withDayOfMonth(1);
                yield DateRange.of(first, first.with(TemporalAdjusters.lastDayOfMonth()));
            }
            case THIS_YEAR -> DateRange.of(today.withDayOfYear(1), today.with(TemporalAdjusters.lastDayOfYear()));
            case ALL_TIME -> DateRange.unbounded();
        };
    }

    public static LocalDate parseDate(String raw) {
        try {
            return LocalDate.parse(raw.strip());
        } catch (DateTimeParseException e) {
            throw new DomainValidationException("Data inválida: '" + raw + "'. Use o formato yyyy-MM-dd.");
        }
    }
}
