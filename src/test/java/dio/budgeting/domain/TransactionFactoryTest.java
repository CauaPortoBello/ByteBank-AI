package dio.budgeting.domain;

import dio.budgeting.domain.exception.DomainValidationException;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionDraft;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.service.TransactionFactory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

class TransactionFactoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);
    private static final Instant NOW = Instant.parse("2026-12-09T15:00:00Z");

    private final TransactionFactory factory = new TransactionFactory();

    private static TransactionDraft draft(String description, BigDecimal amount, TransactionType type,
                                          String category, LocalDate date) {
        return new TransactionDraft(description, amount, type, category, date);
    }

    private List<String> violationsOf(TransactionDraft draft) {
        try {
            factory.create(draft, TODAY, NOW);
        } catch (DomainValidationException e) {
            return e.violations();
        }
        return fail("Era esperada uma DomainValidationException");
    }

    @Test
    void createsValidExpenseNormalizingFields() {
        Transaction t = factory.create(
                draft("  Compras   no\tmercado ", new BigDecimal("85.5"), TransactionType.DESPESA, " alimentação ", null),
                TODAY, NOW);

        assertThat(t.id()).isNotNull();
        assertThat(t.description()).isEqualTo("Compras no mercado");
        assertThat(t.amount()).isEqualByComparingTo("85.50");
        assertThat(t.amount().scale()).isEqualTo(2);
        assertThat(t.type()).isEqualTo(TransactionType.DESPESA);
        assertThat(t.category().name()).isEqualTo("Alimentação");
        assertThat(t.date()).isEqualTo(TODAY);
        assertThat(t.createdAt()).isEqualTo(NOW);
    }

    @Test
    void createsValidIncomeWithExplicitDate() {
        Transaction t = factory.create(
                draft("Salário", new BigDecimal("2500"), TransactionType.RECEITA, "Salário", LocalDate.of(2026, 12, 1)),
                TODAY, NOW);

        assertThat(t.type()).isEqualTo(TransactionType.RECEITA);
        assertThat(t.date()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(t.signedAmount()).isEqualByComparingTo("2500.00");
    }

    @Test
    void expenseHasNegativeSignedAmount() {
        Transaction t = factory.create(
                draft("Cinema", new BigDecimal("40"), TransactionType.DESPESA, "Lazer", null), TODAY, NOW);
        assertThat(t.signedAmount()).isEqualByComparingTo("-40.00");
    }

    @Test
    void rejectsZeroAndNegativeAmounts() {
        assertThat(violationsOf(draft("x", BigDecimal.ZERO, TransactionType.DESPESA, "Outros", null)))
                .contains("O valor deve ser maior que zero.");
        assertThat(violationsOf(draft("x", new BigDecimal("-10"), TransactionType.DESPESA, "Outros", null)))
                .contains("O valor deve ser maior que zero.");
    }

    @Test
    void rejectsMoreThanTwoDecimalPlaces() {
        assertThat(violationsOf(draft("x", new BigDecimal("10.001"), TransactionType.DESPESA, "Outros", null)))
                .contains("O valor deve ter no máximo 2 casas decimais.");
    }

    @Test
    void acceptsTrailingZerosBeyondTwoDecimals() {
        Transaction t = factory.create(
                draft("x", new BigDecimal("10.500"), TransactionType.DESPESA, "Outros", null), TODAY, NOW);
        assertThat(t.amount()).isEqualByComparingTo("10.50");
    }

    @Test
    void rejectsAmountAboveLimit() {
        assertThat(violationsOf(draft("x", new BigDecimal("1000000000.00"), TransactionType.RECEITA, "Outros", null)))
                .anyMatch(v -> v.contains("excede o limite"));
    }

    @Test
    void rejectsMissingRequiredFields() {
        List<String> violations = violationsOf(draft("   ", null, null, "  ", null));
        assertThat(violations).contains(
                "A descrição é obrigatória.",
                "O valor é obrigatório.",
                "O tipo é obrigatório (RECEITA ou DESPESA).",
                "A categoria é obrigatória.");
    }

    @Test
    void rejectsFutureAndAncientDates() {
        assertThat(violationsOf(draft("x", BigDecimal.TEN, TransactionType.DESPESA, "Outros", TODAY.plusDays(1))))
                .contains("A data não pode estar no futuro.");
        assertThat(violationsOf(draft("x", BigDecimal.TEN, TransactionType.DESPESA, "Outros", LocalDate.of(1999, 12, 31))))
                .anyMatch(v -> v.startsWith("A data não pode ser anterior a"));
    }

    @Test
    void rejectsTooLongDescriptionAndCategory() {
        assertThat(violationsOf(draft("a".repeat(256), BigDecimal.TEN, TransactionType.DESPESA, "Outros", null)))
                .anyMatch(v -> v.contains("no máximo 255"));
        assertThat(violationsOf(draft("x", BigDecimal.TEN, TransactionType.DESPESA, "c".repeat(61), null)))
                .anyMatch(v -> v.contains("no máximo 60"));
    }

    @Test
    void reportsAllViolationsAtOnce() {
        List<String> violations = violationsOf(
                draft("", new BigDecimal("-1"), TransactionType.DESPESA, "Outros", TODAY.plusDays(5)));
        assertThat(violations).hasSize(3);
    }

    @Test
    void stripsControlCharactersFromDescription() {
        Transaction t = factory.create(
                draft("Linha1\nLinha2\u0007", BigDecimal.TEN, TransactionType.DESPESA, "Outros", null), TODAY, NOW);
        assertThat(t.description()).isEqualTo("Linha1 Linha2");
    }
}
