package dio.budgeting.application.usecase;

import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.MonthlyHistory;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionFilter;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.repository.TransactionRepository;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Histórico organizado de movimentações: totais mensais (mais recente primeiro).
 * Considera até {@value #MAX_TRANSACTIONS} transações do período.
 */
public class GetTransactionHistoryUseCase {

    public static final int MAX_TRANSACTIONS = 5000;

    private final TransactionRepository repository;

    public GetTransactionHistoryUseCase(TransactionRepository repository) {
        this.repository = repository;
    }

    public List<MonthlyHistory> execute(DateRange range) {
        DateRange safeRange = range == null ? DateRange.unbounded() : range;
        List<Transaction> transactions = repository
                .search(new TransactionFilter(null, null, safeRange), 0, MAX_TRANSACTIONS)
                .items();

        Map<YearMonth, BigDecimal[]> acc = new TreeMap<>(Comparator.reverseOrder());
        Map<YearMonth, Integer> counts = new TreeMap<>(Comparator.reverseOrder());
        for (Transaction t : transactions) {
            YearMonth month = YearMonth.from(t.date());
            BigDecimal[] sums = acc.computeIfAbsent(month, m -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
            if (t.type() == TransactionType.RECEITA) {
                sums[0] = sums[0].add(t.amount());
            } else {
                sums[1] = sums[1].add(t.amount());
            }
            counts.merge(month, 1, Integer::sum);
        }

        List<MonthlyHistory> history = new ArrayList<>();
        acc.forEach((month, sums) ->
                history.add(new MonthlyHistory(month, sums[0], sums[1], sums[0].subtract(sums[1]), counts.get(month))));
        return history;
    }
}
