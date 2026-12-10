package dio.budgeting.domain.repository;

import dio.budgeting.domain.model.Category;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.PagedResult;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionFilter;
import dio.budgeting.domain.model.TransactionId;
import dio.budgeting.domain.model.TransactionType;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

/** Contrato de persistência do domínio. Implementado pela infraestrutura (JPA). */
public interface TransactionRepository {

    Transaction save(Transaction transaction);

    Optional<Transaction> findById(TransactionId id);

    /** Ordenação: data (desc), depois criação (desc). {@code page} começa em 0. */
    PagedResult<Transaction> search(TransactionFilter filter, int page, int size);

    /** Soma de valores de um tipo; {@code category} pode ser nula. Retorna ZERO se não houver registros. */
    BigDecimal sum(TransactionType type, Category category, DateRange range);

    /** Soma por categoria (nome de exibição -> total), ordenada do maior para o menor. */
    Map<String, BigDecimal> sumByCategory(TransactionType type, DateRange range);

    long count(DateRange range);
}
