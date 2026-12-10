package dio.budgeting.domain.model;

import dio.budgeting.domain.exception.DomainValidationException;

import java.util.Objects;
import java.util.UUID;

/** Identificador fortemente tipado de uma transação. */
public record TransactionId(UUID value) {

    public TransactionId {
        Objects.requireNonNull(value, "value");
    }

    public static TransactionId newId() {
        return new TransactionId(UUID.randomUUID());
    }

    public static TransactionId from(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new DomainValidationException("O identificador da transação é obrigatório.");
        }
        try {
            return new TransactionId(UUID.fromString(raw.strip()));
        } catch (IllegalArgumentException e) {
            throw new DomainValidationException("Identificador de transação inválido.");
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
