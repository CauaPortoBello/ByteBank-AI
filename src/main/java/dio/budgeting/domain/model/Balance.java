package dio.budgeting.domain.model;

import java.math.BigDecimal;

public record Balance(DateRange range, BigDecimal totalIncome, BigDecimal totalExpense, BigDecimal balance) {
}
