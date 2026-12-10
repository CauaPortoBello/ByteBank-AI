package dio.budgeting.application.service;

import dio.budgeting.domain.exception.DomainValidationException;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/** Períodos pré-definidos resolvidos pela aplicação (a IA não faz contas de calendário). */
public enum PeriodPreset {
    TODAY,
    YESTERDAY,
    THIS_WEEK,
    LAST_7_DAYS,
    THIS_MONTH,
    LAST_MONTH,
    THIS_YEAR,
    ALL_TIME;

    /** Retorna {@code null} se o texto for vazio (período não informado). */
    public static PeriodPreset parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.strip().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        try {
            return PeriodPreset.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            String valid = Arrays.stream(values()).map(Enum::name).collect(Collectors.joining(", "));
            throw new DomainValidationException("Período inválido: '" + raw + "'. Valores aceitos: " + valid + ".");
        }
    }
}
