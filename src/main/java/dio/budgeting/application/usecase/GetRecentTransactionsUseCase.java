package dio.budgeting.application.usecase;

import dio.budgeting.domain.model.Category;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionFilter;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.repository.TransactionRepository;

import java.util.List;

/** Últimas movimentações (mais recentes primeiro). */
public class GetRecentTransactionsUseCase {

    public static final int DEFAULT_LIMIT = 5;
    public static final int MAX_LIMIT = 50;

    private final TransactionRepository repository;

    public GetRecentTransactionsUseCase(TransactionRepository repository) {
        this.repository = repository;
    }

    public List<Transaction> execute(Integer limit, TransactionType type, String categoryName) {
        int safeLimit = limit == null ? DEFAULT_LIMIT : Math.min(Math.max(limit, 1), MAX_LIMIT);
        Category category = categoryName == null || categoryName.isBlank() ? null : new Category(categoryName);
        TransactionFilter filter = new TransactionFilter(type, category, DateRange.unbounded());
        return repository.search(filter, 0, safeLimit).items();
    }
}
