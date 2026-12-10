package dio.budgeting.application.usecase;

import dio.budgeting.domain.model.Balance;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.repository.TransactionRepository;

import java.math.BigDecimal;

/** Saldo = receitas - despesas no período (sem período = saldo acumulado). Sempre calculado a partir do banco. */
public class GetBalanceUseCase {

    private final TransactionRepository repository;

    public GetBalanceUseCase(TransactionRepository repository) {
        this.repository = repository;
    }

    public Balance execute(DateRange range) {
        DateRange safeRange = range == null ? DateRange.unbounded() : range;
        BigDecimal income = repository.sum(TransactionType.RECEITA, null, safeRange);
        BigDecimal expense = repository.sum(TransactionType.DESPESA, null, safeRange);
        return new Balance(safeRange, income, expense, income.subtract(expense));
    }
}
