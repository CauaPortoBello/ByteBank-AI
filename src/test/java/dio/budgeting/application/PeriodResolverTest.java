package dio.budgeting.application;

import dio.budgeting.application.service.PeriodPreset;
import dio.budgeting.application.service.PeriodResolver;
import dio.budgeting.domain.exception.DomainValidationException;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.support.TestClock;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeriodResolverTest {

    private final PeriodResolver resolver = new PeriodResolver(TestClock.FIXED);

    @Test
    void resolvesPresetsRelativeToTheApplicationClock() {
        assertThat(resolver.forPreset(PeriodPreset.TODAY))
                .isEqualTo(DateRange.of(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 9)));
        assertThat(resolver.forPreset(PeriodPreset.YESTERDAY).from()).isEqualTo(LocalDate.of(2026, 12, 8));
        assertThat(resolver.forPreset(PeriodPreset.THIS_WEEK))
                .isEqualTo(DateRange.of(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 13)));
        assertThat(resolver.forPreset(PeriodPreset.LAST_7_DAYS))
                .isEqualTo(DateRange.of(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 9)));
        assertThat(resolver.forPreset(PeriodPreset.THIS_MONTH))
                .isEqualTo(DateRange.of(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)));
        assertThat(resolver.forPreset(PeriodPreset.LAST_MONTH))
                .isEqualTo(DateRange.of(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));
        assertThat(resolver.forPreset(PeriodPreset.THIS_YEAR))
                .isEqualTo(DateRange.of(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
        assertThat(resolver.forPreset(PeriodPreset.ALL_TIME).isUnbounded()).isTrue();
    }

    @Test
    void explicitDatesOverridePreset() {
        DateRange range = resolver.resolve("THIS_MONTH", "2026-01-10", "2026-01-20", PeriodPreset.ALL_TIME);
        assertThat(range).isEqualTo(DateRange.of(LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 20)));
    }

    @Test
    void usesDefaultWhenNothingInformedAndParsesLenientPresetNames() {
        assertThat(resolver.resolve(null, null, " ", PeriodPreset.ALL_TIME).isUnbounded()).isTrue();
        assertThat(resolver.resolve("this-month", null, null, PeriodPreset.ALL_TIME).from())
                .isEqualTo(LocalDate.of(2026, 12, 1));
    }

    @Test
    void rejectsInvalidPresetsAndDates() {
        assertThatThrownBy(() -> resolver.resolve("QUINZENA", null, null, PeriodPreset.ALL_TIME))
                .isInstanceOf(DomainValidationException.class).hasMessageContaining("Período inválido");
        assertThatThrownBy(() -> resolver.resolve(null, "amanhã", null, PeriodPreset.ALL_TIME))
                .isInstanceOf(DomainValidationException.class).hasMessageContaining("yyyy-MM-dd");
        assertThatThrownBy(() -> resolver.resolve(null, "2026-12-31", "2026-12-01", PeriodPreset.ALL_TIME))
                .isInstanceOf(DomainValidationException.class);
    }
}
