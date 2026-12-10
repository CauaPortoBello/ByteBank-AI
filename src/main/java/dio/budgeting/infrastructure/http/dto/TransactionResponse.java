package dio.budgeting.infrastructure.http.dto;

import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(UUID id, String description, BigDecimal amount, TransactionType type,
                                  String category, LocalDate date, Instant createdAt) {

    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(t.id().value(), t.description(), t.amount(), t.type(),
                t.category().name(), t.date(), t.createdAt());
    }
}
