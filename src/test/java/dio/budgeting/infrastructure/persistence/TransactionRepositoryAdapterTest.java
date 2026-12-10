package dio.budgeting.infrastructure.persistence;

import dio.budgeting.domain.model.Category;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.PagedResult;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionFilter;
import dio.budgeting.domain.model.TransactionId;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.infrastructure.persistence.adapter.TransactionRepositoryAdapter;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Persistência real (JPA + H2 em modo PostgreSQL) através do adaptador do contrato de domínio. */
@Tag("integration")
@DataJpaTest
@Import(TransactionRepositoryAdapter.class)
@ActiveProfiles("test")
class TransactionRepositoryAdapterTest {

    @Autowired
    private TransactionRepositoryAdapter repository;

    private Transaction save(TransactionType type, String amount, String category, String date, String createdAt) {
        return repository.save(new Transaction(TransactionId.newId(), "desc " + amount, new BigDecimal(amount), type,
                new Category(category), LocalDate.parse(date), Instant.parse(createdAt)));
    }

    private void sampleData() {
        save(TransactionType.RECEITA, "2500.00", "Salário", "2026-12-01", "2026-12-01T10:00:00Z");
        save(TransactionType.DESPESA, "50.00", "Alimentação", "2026-12-05", "2026-12-05T10:00:00Z");
        save(TransactionType.DESPESA, "85.00", "alimentacao", "2026-12-09", "2026-12-09T10:00:00Z");
        save(TransactionType.DESPESA, "30.00", "Transporte", "2026-11-20", "2026-11-20T10:00:00Z");
        save(TransactionType.RECEITA, "100.00", "Freelance", "2026-11-15", "2026-11-15T10:00:00Z");
    }

    @Test
    void savesAndFindsById() {
        Transaction saved = save(TransactionType.DESPESA, "85.50", "Alimentação", "2026-12-09", "2026-12-09T10:00:00Z");

        assertThat(repository.findById(saved.id())).contains(saved);
        assertThat(repository.findById(TransactionId.newId())).isEmpty();
    }

    @Test
    void searchOrdersByDateDescendingAndPaginates() {
        sampleData();

        PagedResult<Transaction> firstPage = repository.search(TransactionFilter.none(), 0, 2);
        PagedResult<Transaction> secondPage = repository.search(TransactionFilter.none(), 1, 2);

        assertThat(firstPage.totalElements()).isEqualTo(5);
        assertThat(firstPage.totalPages()).isEqualTo(3);
        assertThat(firstPage.items()).extracting(Transaction::date)
                .containsExactly(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 5));
        assertThat(secondPage.items()).extracting(Transaction::date)
                .containsExactly(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 20));
    }

    @Test
    void searchFiltersByTypeCategoryAndPeriod() {
        sampleData();

        assertThat(repository.search(new TransactionFilter(TransactionType.RECEITA, null, DateRange.unbounded()), 0, 10)
                .totalElements()).isEqualTo(2);
        assertThat(repository.search(new TransactionFilter(null, new Category("ALIMENTAÇÃO"), DateRange.unbounded()), 0, 10)
                .totalElements()).isEqualTo(2);
        assertThat(repository.search(new TransactionFilter(null, null,
                DateRange.of(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))), 0, 10).totalElements()).isEqualTo(2);
        assertThat(repository.search(new TransactionFilter(null, null,
                DateRange.of(LocalDate.of(2026, 12, 5), null)), 0, 10).totalElements()).isEqualTo(2);
        assertThat(repository.search(new TransactionFilter(null, null,
                DateRange.of(null, LocalDate.of(2026, 11, 20))), 0, 10).totalElements()).isEqualTo(2);
    }

    @Test
    void sumsByTypeCategoryAndPeriod() {
        sampleData();

        assertThat(repository.sum(TransactionType.RECEITA, null, DateRange.unbounded())).isEqualByComparingTo("2600.00");
        assertThat(repository.sum(TransactionType.DESPESA, null, DateRange.unbounded())).isEqualByComparingTo("165.00");
        assertThat(repository.sum(TransactionType.DESPESA, new Category("alimentacao"), DateRange.unbounded()))
                .isEqualByComparingTo("135.00");
        assertThat(repository.sum(TransactionType.DESPESA, null,
                DateRange.of(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))).isEqualByComparingTo("135.00");
    }

    @Test
    void sumOfNothingIsZero() {
        assertThat(repository.sum(TransactionType.DESPESA, null, DateRange.unbounded())).isEqualByComparingTo("0.00");
        assertThat(repository.sumByCategory(TransactionType.DESPESA, DateRange.unbounded())).isEmpty();
        assertThat(repository.count(DateRange.unbounded())).isZero();
    }

    @Test
    void sumByCategoryGroupsByNormalizedKeyAndSortsByValue() {
        sampleData();

        assertThat(repository.sumByCategory(TransactionType.DESPESA, DateRange.unbounded()).entrySet())
                .extracting(e -> e.getKey() + "=" + e.getValue().toPlainString())
                .hasSize(2)
                .anyMatch(s -> s.endsWith("=135.00"))
                .anyMatch(s -> s.equals("Transporte=30.00"));
        assertThat(repository.sumByCategory(TransactionType.DESPESA, DateRange.unbounded()).values())
                .extracting(BigDecimal::toPlainString).containsExactly("135.00", "30.00");
        assertThat(repository.count(DateRange.unbounded())).isEqualTo(5);
    }
}
