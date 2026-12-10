package dio.budgeting.application.usecase;

import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.FinancialSummary;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.repository.TransactionRepository;

import java.math.BigDecimal;

public class GetFinancialSummaryUseCase {

    private final TransactionRepository repository;

    public GetFinancialSummaryUseCase(TransactionRepository repository) {
        this.repository = repository;
    }

    public FinancialSummary execute(DateRange range) {
        DateRange safeRange = range == null ? DateRange.unbounded() : range;
        BigDecimal income = repository.sum(TransactionType.RECEITA, null, safeRange);
        BigDecimal expense = repository.sum(TransactionType.DESPESA, null, safeRange);
        return new FinancialSummary(
                safeRange,
                income,
                expense,
                income.subtract(expense),
                repository.count(safeRange),
                repository.sumByCategory(TransactionType.DESPESA, safeRange),
                repository.sumByCategory(TransactionType.RECEITA, safeRange));
    }
}
