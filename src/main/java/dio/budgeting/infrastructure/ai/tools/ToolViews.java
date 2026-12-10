package dio.budgeting.infrastructure.ai.tools;

import dio.budgeting.domain.model.Balance;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.FinancialSummary;
import dio.budgeting.domain.model.Totals;
import dio.budgeting.domain.model.Transaction;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Representações enxutas (datas como texto ISO) enviadas ao modelo como resultado de ferramentas. */
public final class ToolViews {

    private ToolViews() {
    }

    public record TransactionView(String id, String description, BigDecimal amount, String type,
                                  String category, String date) {
        public static TransactionView from(Transaction t) {
            return new TransactionView(t.id().toString(), t.description(), t.amount(), t.type().name(),
                    t.category().name(), t.date().toString());
        }
    }

    public record TransactionListView(int count, List<TransactionView> transactions) {
    }

    public record BalanceView(String from, String to, BigDecimal totalIncome, BigDecimal totalExpense,
                              BigDecimal balance) {
        public static BalanceView from(Balance b) {
            return new BalanceView(date(b.range(), true), date(b.range(), false), b.totalIncome(),
                    b.totalExpense(), b.balance());
        }
    }

    public record TotalsView(String type, String category, String from, String to, BigDecimal total,
                             Map<String, BigDecimal> byCategory) {
        public static TotalsView from(Totals t) {
            return new TotalsView(t.type().name(), t.category() == null ? null : t.category().name(),
                    date(t.range(), true), date(t.range(), false), t.total(), t.byCategory());
        }
    }

    public record SummaryView(String from, String to, BigDecimal totalIncome, BigDecimal totalExpense,
                              BigDecimal balance, long transactionCount,
                              Map<String, BigDecimal> expensesByCategory,
                              Map<String, BigDecimal> incomeByCategory) {
        public static SummaryView from(FinancialSummary s) {
            return new SummaryView(date(s.range(), true), date(s.range(), false), s.totalIncome(),
                    s.totalExpense(), s.balance(), s.transactionCount(), s.expensesByCategory(),
                    s.incomeByCategory());
        }
    }

    private static String date(DateRange range, boolean from) {
        var value = from ? range.from() : range.to();
        return value == null ? null : value.toString();
    }
}
