package dio.budgeting.support;

import dio.budgeting.domain.model.Category;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.PagedResult;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionFilter;
import dio.budgeting.domain.model.TransactionId;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.repository.TransactionRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Fake em memória do contrato de repositório, para testar casos de uso sem banco. */
public class InMemoryTransactionRepository implements TransactionRepository {

    private final List<Transaction> data = new ArrayList<>();

    @Override
    public Transaction save(Transaction transaction) {
        data.removeIf(t -> t.id().equals(transaction.id()));
        data.add(transaction);
        return transaction;
    }

    @Override
    public Optional<Transaction> findById(TransactionId id) {
        return data.stream().filter(t -> t.id().equals(id)).findFirst();
    }

    @Override
    public PagedResult<Transaction> search(TransactionFilter filter, int page, int size) {
        List<Transaction> all = data.stream()
                .filter(t -> matches(t, filter.type(), filter.category(), filter.range()))
                .sorted(Comparator.comparing(Transaction::date).thenComparing(Transaction::createdAt).reversed())
                .toList();
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());
        return new PagedResult<>(all.subList(from, to), all.size(), page, size);
    }

    @Override
    public BigDecimal sum(TransactionType type, Category category, DateRange range) {
        return data.stream()
                .filter(t -> matches(t, type, category, range))
                .map(Transaction::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2);
    }

    @Override
    public Map<String, BigDecimal> sumByCategory(TransactionType type, DateRange range) {
        Map<String, BigDecimal> byKey = new LinkedHashMap<>();
        Map<String, String> names = new LinkedHashMap<>();
        data.stream().filter(t -> matches(t, type, null, range)).forEach(t -> {
            byKey.merge(t.category().key(), t.amount(), BigDecimal::add);
            names.putIfAbsent(t.category().key(), t.category().name());
        });
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        byKey.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .forEach(e -> result.put(names.get(e.getKey()), e.getValue().setScale(2)));
        return result;
    }

    @Override
    public long count(DateRange range) {
        return data.stream().filter(t -> matches(t, null, null, range)).count();
    }

    public int size() {
        return data.size();
    }

    private static boolean matches(Transaction t, TransactionType type, Category category, DateRange range) {
        return (type == null || t.type() == type)
                && (category == null || t.category().key().equals(category.key()))
                && (range == null || range.contains(t.date()));
    }
}
