package dio.budgeting.domain.model;

import java.math.BigDecimal;
import java.util.Map;

public record FinancialSummary(DateRange range,
                               BigDecimal totalIncome,
                               BigDecimal totalExpense,
                               BigDecimal balance,
                               long transactionCount,
                               Map<String, BigDecimal> expensesByCategory,
                               Map<String, BigDecimal> incomeByCategory) {
}
