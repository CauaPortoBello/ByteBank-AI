package dio.budgeting.domain.model;

/** Critérios opcionais de busca. Campos nulos significam "sem restrição". */
public record TransactionFilter(TransactionType type, Category category, DateRange range) {

    public TransactionFilter {
        if (range == null) {
            range = DateRange.unbounded();
        }
    }

    public static TransactionFilter none() {
        return new TransactionFilter(null, null, DateRange.unbounded());
    }
}
