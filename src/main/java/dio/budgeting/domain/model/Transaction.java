package dio.budgeting.domain.model;

import dio.budgeting.domain.exception.DomainValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/** Receita ou despesa registrada. Imutável; invariantes verificadas na construção. */
public record Transaction(TransactionId id,
                          String description,
                          BigDecimal amount,
                          TransactionType type,
                          Category category,
                          LocalDate date,
                          Instant createdAt) {

    public Transaction {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(createdAt, "createdAt");
        if (description.isBlank()) {
            throw new DomainValidationException("A descrição é obrigatória.");
        }
        if (amount.signum() <= 0) {
            throw new DomainValidationException("O valor da transação deve ser maior que zero.");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new DomainValidationException("O valor deve ter no máximo 2 casas decimais.");
        }
        amount = amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    /** Valor com sinal: receitas positivas, despesas negativas. */
    public BigDecimal signedAmount() {
        return type == TransactionType.RECEITA ? amount : amount.negate();
    }
}
