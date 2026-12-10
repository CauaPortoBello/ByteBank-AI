package dio.budgeting.domain.model;

import dio.budgeting.domain.exception.DomainValidationException;

import java.util.Locale;

public enum TransactionType {
    RECEITA,
    DESPESA;

    /** Aceita RECEITA/DESPESA (e os equivalentes INCOME/EXPENSE), sem diferenciar maiúsculas. */
    public static TransactionType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new DomainValidationException("O tipo é obrigatório (RECEITA ou DESPESA).");
        }
        return switch (raw.strip().toUpperCase(Locale.ROOT)) {
            case "RECEITA", "INCOME" -> RECEITA;
            case "DESPESA", "EXPENSE" -> DESPESA;
            default -> throw new DomainValidationException("Tipo inválido: use RECEITA ou DESPESA.");
        };
    }
}
