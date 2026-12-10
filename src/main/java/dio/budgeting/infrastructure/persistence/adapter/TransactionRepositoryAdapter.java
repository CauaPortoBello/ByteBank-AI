package dio.budgeting.infrastructure.persistence.adapter;

import dio.budgeting.domain.model.Category;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.PagedResult;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionFilter;
import dio.budgeting.domain.model.TransactionId;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.repository.TransactionRepository;
import dio.budgeting.infrastructure.persistence.entity.TransactionEntity;
import dio.budgeting.infrastructure.persistence.repository.TransactionJpaRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Adaptador JPA do contrato {@link TransactionRepository}. Consultas dinâmicas usam a Criteria API
 * (evita o problema de parâmetros nulos tipados do PostgreSQL com "(:p is null or ...)").
 */
@Repository
@Transactional(readOnly = true)
public class TransactionRepositoryAdapter implements TransactionRepository {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    @PersistenceContext
    private EntityManager em;

    private final TransactionJpaRepository jpa;

    public TransactionRepositoryAdapter(TransactionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public Transaction save(Transaction transaction) {
        return jpa.save(TransactionEntity.fromDomain(transaction)).toDomain();
    }

    @Override
    public Optional<Transaction> findById(TransactionId id) {
        return jpa.findById(id.value()).map(TransactionEntity::toDomain);
    }

    @Override
    public PagedResult<Transaction> search(TransactionFilter filter, int page, int size) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<TransactionEntity> query = cb.createQuery(TransactionEntity.class);
        Root<TransactionEntity> root = query.from(TransactionEntity.class);
        query.select(root)
                .where(predicates(cb, root, filter.type(), filter.category(), filter.range()))
                .orderBy(cb.desc(root.get("date")), cb.desc(root.get("createdAt")));

        int offset = (int) Math.min((long) page * size, Integer.MAX_VALUE);
        List<Transaction> items = em.createQuery(query)
                .setFirstResult(offset)
                .setMaxResults(size)
                .getResultList().stream()
                .map(TransactionEntity::toDomain)
                .toList();

        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<TransactionEntity> countRoot = countQuery.from(TransactionEntity.class);
        countQuery.select(cb.count(countRoot))
                .where(predicates(cb, countRoot, filter.type(), filter.category(), filter.range()));
        long total = em.createQuery(countQuery).getSingleResult();

        return new PagedResult<>(items, total, page, size);
    }

    @Override
    public BigDecimal sum(TransactionType type, Category category, DateRange range) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<BigDecimal> query = cb.createQuery(BigDecimal.class);
        Root<TransactionEntity> root = query.from(TransactionEntity.class);
        query.select(cb.sum(root.<BigDecimal>get("amount")))
                .where(predicates(cb, root, type, category, range));
        BigDecimal result = em.createQuery(query).getSingleResult();
        return result == null ? ZERO : result.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public Map<String, BigDecimal> sumByCategory(TransactionType type, DateRange range) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Tuple> query = cb.createTupleQuery();
        Root<TransactionEntity> root = query.from(TransactionEntity.class);
        Expression<String> name = cb.least(root.<String>get("categoryName"));
        Expression<BigDecimal> total = cb.sum(root.<BigDecimal>get("amount"));
        query.multiselect(name.alias("name"), total.alias("total"))
                .where(predicates(cb, root, type, null, range))
                .groupBy(root.get("categoryKey"));

        Map<String, BigDecimal> result = new LinkedHashMap<>();
        em.createQuery(query).getResultList().stream()
                .sorted(Comparator.comparing((Tuple t) -> t.get("total", BigDecimal.class)).reversed())
                .forEach(t -> result.put(t.get("name", String.class),
                        t.get("total", BigDecimal.class).setScale(2, RoundingMode.HALF_UP)));
        return result;
    }

    @Override
    public long count(DateRange range) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Long> query = cb.createQuery(Long.class);
        Root<TransactionEntity> root = query.from(TransactionEntity.class);
        query.select(cb.count(root)).where(predicates(cb, root, null, null, range));
        return em.createQuery(query).getSingleResult();
    }

    private Predicate[] predicates(CriteriaBuilder cb, Root<TransactionEntity> root, TransactionType type,
                                   Category category, DateRange range) {
        List<Predicate> predicates = new ArrayList<>();
        if (type != null) {
            predicates.add(cb.equal(root.get("type"), type));
        }
        if (category != null) {
            predicates.add(cb.equal(root.get("categoryKey"), category.key()));
        }
        if (range != null && range.from() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("date"), range.from()));
        }
        if (range != null && range.to() != null) {
            predicates.add(cb.lessThanOrEqualTo(root.<LocalDate>get("date"), range.to()));
        }
        return predicates.toArray(new Predicate[0]);
    }
}
