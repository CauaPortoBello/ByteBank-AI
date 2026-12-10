package dio.budgeting.domain;

import dio.budgeting.domain.exception.DomainValidationException;
import dio.budgeting.domain.model.Category;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.TransactionId;
import dio.budgeting.domain.model.TransactionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelTest {

    @Test
    void categoryIsNormalizedAndAccentInsensitiveByKey() {
        Category a = new Category("  ALIMENTAÇÃO ");
        Category b = new Category("alimentacao");

        assertThat(a.name()).isEqualTo("Alimentação");
        assertThat(a.key()).isEqualTo("alimentacao");
        assertThat(b.key()).isEqualTo(a.key());
    }

    @Test
    void categoryRejectsBlankAndTooLong() {
        assertThatThrownBy(() -> new Category("   ")).isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> new Category(null)).isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> new Category("x".repeat(61))).isInstanceOf(DomainValidationException.class);
    }

    @Test
    void dateRangeValidatesOrderAndContains() {
        DateRange range = DateRange.of(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertThat(range.contains(LocalDate.of(2026, 12, 1))).isTrue();
        assertThat(range.contains(LocalDate.of(2026, 12, 31))).isTrue();
        assertThat(range.contains(LocalDate.of(2027, 1, 1))).isFalse();
        assertThat(DateRange.unbounded().isUnbounded()).isTrue();
        assertThatThrownBy(() -> DateRange.of(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1)))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void transactionTypeParseAcceptsAliasesAndRejectsUnknown() {
        assertThat(TransactionType.parse("receita")).isEqualTo(TransactionType.RECEITA);
        assertThat(TransactionType.parse("EXPENSE")).isEqualTo(TransactionType.DESPESA);
        assertThatThrownBy(() -> TransactionType.parse("transferencia")).isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> TransactionType.parse(" ")).isInstanceOf(DomainValidationException.class);
    }

    @Test
    void transactionIdParsing() {
        TransactionId id = TransactionId.newId();
        assertThat(TransactionId.from(id.toString())).isEqualTo(id);
        assertThatThrownBy(() -> TransactionId.from("nao-e-uuid")).isInstanceOf(DomainValidationException.class);
    }
}
