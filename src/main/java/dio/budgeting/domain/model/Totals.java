package dio.budgeting.domain.model;

import java.math.BigDecimal;
import java.util.Map;

/** Soma de um tipo de transação; {@code byCategory} só é preenchido quando nenhuma categoria foi filtrada. */
public record Totals(TransactionType type,
                     Category category,
                     DateRange range,
                     BigDecimal total,
                     Map<String, BigDecimal> byCategory) {
}
