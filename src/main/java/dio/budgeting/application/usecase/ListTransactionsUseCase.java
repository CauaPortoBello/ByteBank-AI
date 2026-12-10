package dio.budgeting.application.usecase;

import dio.budgeting.domain.model.PagedResult;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionFilter;
import dio.budgeting.domain.repository.TransactionRepository;

/** Lista paginada com filtros por tipo, categoria e período. */
public class ListTransactionsUseCase {

    public static final int MAX_PAGE_SIZE = 100;

    private final TransactionRepository repository;

    public ListTransactionsUseCase(TransactionRepository repository) {
        this.repository = repository;
    }

    public PagedResult<Transaction> execute(TransactionFilter filter, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return repository.search(filter == null ? TransactionFilter.none() : filter, safePage, safeSize);
    }
}
