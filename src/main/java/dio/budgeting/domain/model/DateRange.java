package dio.budgeting.domain.model;

import dio.budgeting.domain.exception.DomainValidationException;

import java.time.LocalDate;

/** Intervalo fechado de datas. Qualquer extremidade pode ser nula (aberta). */
public record DateRange(LocalDate from, LocalDate to) {

    public DateRange {
        if (from != null && to != null && from.isAfter(to)) {
            throw new DomainValidationException("A data inicial não pode ser posterior à data final.");
        }
    }

    public static DateRange unbounded() {
        return new DateRange(null, null);
    }

    public static DateRange of(LocalDate from, LocalDate to) {
        return new DateRange(from, to);
    }

    public boolean isUnbounded() {
        return from == null && to == null;
    }

    public boolean contains(LocalDate date) {
        return (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
    }
}
