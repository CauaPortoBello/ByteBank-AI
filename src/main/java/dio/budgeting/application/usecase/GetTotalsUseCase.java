package dio.budgeting.application.usecase;

import dio.budgeting.domain.model.Category;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.Totals;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.repository.TransactionRepository;

import java.math.BigDecimal;
import java.util.Map;

/** Soma de receitas ou despesas, opcionalmente por categoria e período. */
public class GetTotalsUseCase {

    private final TransactionRepository repository;

    public GetTotalsUseCase(TransactionRepository repository) {
        this.repository = repository;
    }

    public Totals execute(TransactionType type, String categoryName, DateRange range) {
        DateRange safeRange = range == null ? DateRange.unbounded() : range;
        if (categoryName != null && !categoryName.isBlank()) {
            Category category = new Category(categoryName);
            BigDecimal total = repository.sum(type, category, safeRange);
            return new Totals(type, category, safeRange, total, Map.of());
        }
        BigDecimal total = repository.sum(type, null, safeRange);
        return new Totals(type, null, safeRange, total, repository.sumByCategory(type, safeRange));
    }
}
