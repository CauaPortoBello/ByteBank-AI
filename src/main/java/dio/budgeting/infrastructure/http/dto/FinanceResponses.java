package dio.budgeting.infrastructure.http.dto;

import dio.budgeting.domain.model.Balance;
import dio.budgeting.domain.model.FinancialSummary;
import dio.budgeting.domain.model.MonthlyHistory;
import dio.budgeting.domain.model.Totals;
import dio.budgeting.domain.model.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/** Respostas dos endpoints de resumo financeiro. */
public final class FinanceResponses {

    private FinanceResponses() {
    }

    public record BalanceResponse(LocalDate from, LocalDate to, BigDecimal totalIncome, BigDecimal totalExpense,
                                  BigDecimal balance) {
        public static BalanceResponse from(Balance b) {
            return new BalanceResponse(b.range().from(), b.range().to(), b.totalIncome(), b.totalExpense(),
                    b.balance());
        }
    }

    public record TotalsResponse(TransactionType type, String category, LocalDate from, LocalDate to,
                                 BigDecimal total, Map<String, BigDecimal> byCategory) {
        public static TotalsResponse from(Totals t) {
            return new TotalsResponse(t.type(), t.category() == null ? null : t.category().name(),
                    t.range().from(), t.range().to(), t.total(), t.byCategory());
        }
    }

    public record SummaryResponse(LocalDate from, LocalDate to, BigDecimal totalIncome, BigDecimal totalExpense,
                                  BigDecimal balance, long transactionCount,
                                  Map<String, BigDecimal> expensesByCategory,
                                  Map<String, BigDecimal> incomeByCategory) {
        public static SummaryResponse from(FinancialSummary s) {
            return new SummaryResponse(s.range().from(), s.range().to(), s.totalIncome(), s.totalExpense(),
                    s.balance(), s.transactionCount(), s.expensesByCategory(), s.incomeByCategory());
        }
    }

    public record MonthlyHistoryResponse(String month, BigDecimal income, BigDecimal expense, BigDecimal net,
                                         int transactionCount) {
        public static MonthlyHistoryResponse from(MonthlyHistory h) {
            return new MonthlyHistoryResponse(h.month().toString(), h.income(), h.expense(), h.net(),
                    h.transactionCount());
        }
    }
}
