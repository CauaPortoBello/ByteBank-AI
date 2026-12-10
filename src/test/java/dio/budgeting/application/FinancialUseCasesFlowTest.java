package dio.budgeting.application;

import dio.budgeting.domain.exception.TransactionNotFoundException;
import dio.budgeting.domain.model.Balance;
import dio.budgeting.domain.model.Category;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.FinancialSummary;
import dio.budgeting.domain.model.MonthlyHistory;
import dio.budgeting.domain.model.PagedResult;
import dio.budgeting.domain.model.Totals;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionFilter;
import dio.budgeting.domain.model.TransactionId;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.support.TestContext;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Fluxo integrado dos casos de uso (registro + consultas) sobre um repositório em memória. */
class FinancialUseCasesFlowTest {

    private final TestContext ctx = new TestContext().withSampleData();

    @Test
    void balanceIsIncomeMinusExpenseOverAllHistory() {
        Balance balance = ctx.balance.execute(DateRange.unbounded());

        assertThat(balance.totalIncome()).isEqualByComparingTo("2600.00");
        assertThat(balance.totalExpense()).isEqualByComparingTo("165.00");
        assertThat(balance.balance()).isEqualByComparingTo("2435.00");
    }

    @Test
    void balanceForCurrentMonthOnly() {
        Balance balance = ctx.balance.execute(ctx.periods.forPreset(dio.budgeting.application.service.PeriodPreset.THIS_MONTH));

        assertThat(balance.totalIncome()).isEqualByComparingTo("2500.00");
        assertThat(balance.totalExpense()).isEqualByComparingTo("135.00");
        assertThat(balance.balance()).isEqualByComparingTo("2365.00");
    }

    @Test
    void emptyDatabaseYieldsZeroBalance() {
        TestContext empty = new TestContext();
        Balance balance = empty.balance.execute(DateRange.unbounded());
        assertThat(balance.balance()).isEqualByComparingTo("0.00");
    }

    @Test
    void totalsByCategoryAreAccentAndCaseInsensitive() {
        Totals food = ctx.totals.execute(TransactionType.DESPESA, "ALIMENTACAO", DateRange.unbounded());

        assertThat(food.total()).isEqualByComparingTo("135.00");
        assertThat(food.category().key()).isEqualTo("alimentacao");
        assertThat(food.byCategory()).isEmpty();
    }

    @Test
    void totalsWithoutCategoryIncludeBreakdownSortedByValue() {
        Totals expenses = ctx.totals.execute(TransactionType.DESPESA, null, DateRange.unbounded());

        assertThat(expenses.total()).isEqualByComparingTo("165.00");
        assertThat(expenses.byCategory().keySet()).containsExactly("Alimentação", "Transporte");
        assertThat(expenses.byCategory().get("Alimentação")).isEqualByComparingTo("135.00");
    }

    @Test
    void incomeTotalsAndUnknownCategoryReturnZero() {
        assertThat(ctx.totals.execute(TransactionType.RECEITA, null, DateRange.unbounded()).total())
                .isEqualByComparingTo("2600.00");
        assertThat(ctx.totals.execute(TransactionType.DESPESA, "Viagens", DateRange.unbounded()).total())
                .isEqualByComparingTo("0.00");
    }

    @Test
    void summaryAggregatesEverything() {
        FinancialSummary summary = ctx.summary.execute(DateRange.unbounded());

        assertThat(summary.totalIncome()).isEqualByComparingTo("2600.00");
        assertThat(summary.totalExpense()).isEqualByComparingTo("165.00");
        assertThat(summary.balance()).isEqualByComparingTo("2435.00");
        assertThat(summary.transactionCount()).isEqualTo(5);
        assertThat(summary.expensesByCategory()).containsOnlyKeys("Alimentação", "Transporte");
        assertThat(summary.incomeByCategory()).containsOnlyKeys("Salário", "Freelance");
    }

    @Test
    void recentTransactionsAreNewestFirstAndLimited() {
        List<Transaction> recent = ctx.recent.execute(3, null, null);

        assertThat(recent).extracting(Transaction::date)
                .containsExactly(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 1));
        assertThat(ctx.recent.execute(2, TransactionType.DESPESA, "transporte")).hasSize(1);
        assertThat(ctx.recent.execute(null, null, null)).hasSize(5);
        assertThat(ctx.recent.execute(9999, null, null)).hasSize(5);
    }

    @Test
    void listFiltersByTypeCategoryAndPeriodWithPagination() {
        PagedResult<Transaction> expenses =
                ctx.list.execute(new TransactionFilter(TransactionType.DESPESA, null, DateRange.unbounded()), 0, 2);
        assertThat(expenses.items()).hasSize(2);
        assertThat(expenses.totalElements()).isEqualTo(3);
        assertThat(expenses.totalPages()).isEqualTo(2);

        PagedResult<Transaction> november = ctx.list.execute(new TransactionFilter(null, null,
                DateRange.of(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))), 0, 20);
        assertThat(november.totalElements()).isEqualTo(2);

        PagedResult<Transaction> food = ctx.list.execute(
                new TransactionFilter(null, new Category("alimentação"), DateRange.unbounded()), 0, 20);
        assertThat(food.items()).extracting(t -> t.amount().toPlainString()).containsExactly("85.00", "50.00");
    }

    @Test
    void listClampsInvalidPagination() {
        PagedResult<Transaction> page = ctx.list.execute(null, -3, 0);
        assertThat(page.page()).isZero();
        assertThat(page.size()).isEqualTo(1);
    }

    @Test
    void historyGroupsByMonthNewestFirst() {
        List<MonthlyHistory> history = ctx.history.execute(DateRange.unbounded());

        assertThat(history).extracting(MonthlyHistory::month)
                .containsExactly(YearMonth.of(2026, 12), YearMonth.of(2026, 11));
        MonthlyHistory december = history.get(0);
        assertThat(december.income()).isEqualByComparingTo("2500.00");
        assertThat(december.expense()).isEqualByComparingTo("135.00");
        assertThat(december.net()).isEqualByComparingTo("2365.00");
        assertThat(december.transactionCount()).isEqualTo(3);
        assertThat(history.get(1).net()).isEqualByComparingTo("70.00");
    }

    @Test
    void getByIdReturnsTransactionOrThrows() {
        Transaction any = ctx.recent.execute(1, null, null).get(0);

        assertThat(ctx.getTransaction.execute(any.id())).isEqualTo(any);
        assertThatThrownBy(() -> ctx.getTransaction.execute(TransactionId.newId()))
                .isInstanceOf(TransactionNotFoundException.class);
    }
}
