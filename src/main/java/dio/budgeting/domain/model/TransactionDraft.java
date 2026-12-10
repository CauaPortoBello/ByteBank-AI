package dio.budgeting.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Dados brutos de uma transação ainda não validada. */
public record TransactionDraft(String description,
                               BigDecimal amount,
                               TransactionType type,
                               String category,
                               LocalDate date) {
}
