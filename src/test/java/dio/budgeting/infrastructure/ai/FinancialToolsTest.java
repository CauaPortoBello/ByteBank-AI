package dio.budgeting.infrastructure.ai;

import dio.budgeting.application.usecase.RegisterTransactionUseCase;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.infrastructure.ai.tools.FinancialCommandTools;
import dio.budgeting.infrastructure.ai.tools.FinancialQueryTools;
import dio.budgeting.infrastructure.ai.tools.ToolResult;
import dio.budgeting.infrastructure.ai.tools.ToolViews.BalanceView;
import dio.budgeting.infrastructure.ai.tools.ToolViews.SummaryView;
import dio.budgeting.infrastructure.ai.tools.ToolViews.TotalsView;
import dio.budgeting.infrastructure.ai.tools.ToolViews.TransactionListView;
import dio.budgeting.infrastructure.ai.tools.ToolViews.TransactionView;
import dio.budgeting.support.TestClock;
import dio.budgeting.support.TestContext;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.ai.tool.annotation.Tool;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tool Calling: as ferramentas só chamam casos de uso e devolvem resultados controlados. */
class FinancialToolsTest {

    private final TestContext ctx = new TestContext().withSampleData();

    private FinancialQueryTools query() {
        return new FinancialQueryTools(ctx.balance, ctx.totals, ctx.summary, ctx.recent, ctx.periods);
    }

    private FinancialCommandTools commands(int maxWrites) {
        return new FinancialCommandTools(ctx.register, maxWrites);
    }

    // ------------------------------------------------------------------ escrita

    @Test
    void registerExpenseCallsTheUseCaseAndPersists() {
        int before = ctx.repository.size();

        ToolResult result = commands(3).registerExpense("Compras no supermercado", new BigDecimal("85.5"), "Mercado", null);

        assertThat(result.success()).isTrue();
        TransactionView view = (TransactionView) result.data();
        assertThat(view.type()).isEqualTo("DESPESA");
        assertThat(view.amount()).isEqualByComparingTo("85.50");
        assertThat(view.category()).isEqualTo("Mercado");
        assertThat(view.date()).isEqualTo(TestClock.TODAY.toString());
        assertThat(ctx.repository.size()).isEqualTo(before + 1);
    }

    @Test
    void registerIncomeWithExplicitDate() {
        ToolResult result = commands(3).registerIncome("Venda", new BigDecimal("300"), "Vendas", "2026-12-03");

        assertThat(result.success()).isTrue();
        assertThat(((TransactionView) result.data()).type()).isEqualTo("RECEITA");
        assertThat(((TransactionView) result.data()).date()).isEqualTo("2026-12-03");
    }

    @Test
    void invalidValuesBecomeControlledErrorsAndNothingIsPersisted() {
        int before = ctx.repository.size();
        FinancialCommandTools tools = commands(5);

        ToolResult negative = tools.registerExpense("x", new BigDecimal("-10"), "Outros", null);
        ToolResult badDate = tools.registerExpense("x", BigDecimal.TEN, "Outros", "ontem");
        ToolResult future = tools.registerExpense("x", BigDecimal.TEN, "Outros", "2027-01-01");
        ToolResult missing = tools.registerIncome("x", null, "Outros", null);

        assertThat(negative.success()).isFalse();
        assertThat(negative.message()).contains("maior que zero");
        assertThat(badDate.message()).contains("yyyy-MM-dd");
        assertThat(future.message()).contains("futuro");
        assertThat(missing.success()).isFalse();
        assertThat(ctx.repository.size()).isEqualTo(before);
    }

    @Test
    void limitsTheNumberOfWritesPerRequest() {
        FinancialCommandTools tools = commands(2);

        assertThat(tools.registerExpense("a", BigDecimal.ONE, "Outros", null).success()).isTrue();
        assertThat(tools.registerExpense("b", BigDecimal.ONE, "Outros", null).success()).isTrue();
        ToolResult third = tools.registerExpense("c", BigDecimal.ONE, "Outros", null);

        assertThat(third.success()).isFalse();
        assertThat(third.message()).contains("Limite de 2");
    }

    @Test
    void ignoresIdenticalDuplicateInTheSameRequestButAllowsRetryAfterFailure() {
        FinancialCommandTools tools = commands(5);

        assertThat(tools.registerExpense("Café", new BigDecimal("8"), "Alimentação", null).success()).isTrue();
        ToolResult duplicate = tools.registerExpense("Café", new BigDecimal("8"), "Alimentação", null);
        assertThat(duplicate.success()).isFalse();
        assertThat(duplicate.message()).contains("duplicado");

        assertThat(tools.registerExpense("Ruim", new BigDecimal("-1"), "Outros", null).success()).isFalse();
        assertThat(tools.registerExpense("Ruim", new BigDecimal("1"), "Outros", null).success()).isTrue();
    }

    @Test
    void passesExactlyWhatTheModelSentToTheUseCase() {
        RegisterTransactionUseCase useCase = Mockito.mock(RegisterTransactionUseCase.class);
        Transaction stub = ctx.recent.execute(1, null, null).get(0);
        when(useCase.execute(any(RegisterTransactionUseCase.Command.class))).thenReturn(stub);

        commands2(useCase).registerExpense("Uber", new BigDecimal("23.90"), "Transporte", "2026-12-08");

        ArgumentCaptor<RegisterTransactionUseCase.Command> captor =
                ArgumentCaptor.forClass(RegisterTransactionUseCase.Command.class);
        verify(useCase).execute(captor.capture());
        RegisterTransactionUseCase.Command command = captor.getValue();
        assertThat(command.type()).isEqualTo(TransactionType.DESPESA);
        assertThat(command.description()).isEqualTo("Uber");
        assertThat(command.amount()).isEqualByComparingTo("23.90");
        assertThat(command.category()).isEqualTo("Transporte");
        assertThat(command.date()).isEqualTo(LocalDate.of(2026, 12, 8));
    }

    @Test
    void unexpectedFailuresDoNotLeakInternalDetailsToTheModel() {
        RegisterTransactionUseCase useCase = Mockito.mock(RegisterTransactionUseCase.class);
        when(useCase.execute(any(RegisterTransactionUseCase.Command.class)))
                .thenThrow(new IllegalStateException("jdbc:postgresql://host password=segredo"));

        ToolResult result = commands2(useCase).registerIncome("x", BigDecimal.TEN, "Outros", null);

        assertThat(result.success()).isFalse();
        assertThat(result.message()).isEqualTo("Falha ao registrar a transação.");
        assertThat(result.message()).doesNotContain("segredo");
    }

    private static FinancialCommandTools commands2(RegisterTransactionUseCase useCase) {
        return new FinancialCommandTools(useCase, 3);
    }

    // ------------------------------------------------------------------ consulta

    @Test
    void balanceToolReturnsDatabaseValues() {
        BalanceView all = (BalanceView) query().getBalance(null, null, null).data();
        assertThat(all.balance()).isEqualByComparingTo("2435.00");

        BalanceView month = (BalanceView) query().getBalance("THIS_MONTH", null, null).data();
        assertThat(month.balance()).isEqualByComparingTo("2365.00");
        assertThat(month.from()).isEqualTo("2026-12-01");
        assertThat(month.to()).isEqualTo("2026-12-31");
    }

    @Test
    void expensesToolByCategoryAndWithBreakdown() {
        TotalsView transport = (TotalsView) query().getExpenses("transporte", null, null, null).data();
        assertThat(transport.total()).isEqualByComparingTo("30.00");
        assertThat(transport.category()).isEqualTo("Transporte");

        TotalsView all = (TotalsView) query().getExpenses(null, "ALL_TIME", null, null).data();
        assertThat(all.total()).isEqualByComparingTo("165.00");
        assertThat(all.byCategory()).containsOnlyKeys("Alimentação", "Transporte");
    }

    @Test
    void incomeToolWithExplicitDates() {
        TotalsView november = (TotalsView) query().getIncome(null, null, "2026-11-01", "2026-11-30").data();
        assertThat(november.total()).isEqualByComparingTo("100.00");
    }

    @Test
    void recentToolHonorsLimitAndTypeFilter() {
        TransactionListView list = (TransactionListView) query().listRecentTransactions(2, "DESPESA", null).data();
        assertThat(list.count()).isEqualTo(2);
        assertThat(list.transactions()).allMatch(t -> t.type().equals("DESPESA"));
        assertThat(list.transactions().get(0).date()).isEqualTo("2026-12-09");
    }

    @Test
    void summaryTool() {
        SummaryView summary = (SummaryView) query().getFinancialSummary("LAST_MONTH", null, null).data();
        assertThat(summary.totalIncome()).isEqualByComparingTo("100.00");
        assertThat(summary.totalExpense()).isEqualByComparingTo("30.00");
        assertThat(summary.transactionCount()).isEqualTo(2);
    }

    @Test
    void invalidArgumentsReturnErrorsInsteadOfThrowing() {
        FinancialQueryTools tools = query();

        assertThat(tools.getBalance("QUINZENA", null, null).success()).isFalse();
        assertThat(tools.getExpenses(null, null, "31/12/2026", null).message()).contains("yyyy-MM-dd");
        assertThat(tools.listRecentTransactions(5, "TRANSFERENCIA", null).success()).isFalse();
        assertThat(tools.getFinancialSummary(null, "2026-12-31", "2026-12-01").success()).isFalse();
    }

    // ------------------------------------------------------------------ separação leitura/escrita

    @Test
    void queryAndCommandToolsAreSeparatedAndNamedAsDocumented() {
        assertThat(toolNames(FinancialQueryTools.class)).containsExactlyInAnyOrder(
                "get_balance", "get_expenses", "get_income", "list_recent_transactions", "get_financial_summary");
        assertThat(toolNames(FinancialCommandTools.class)).containsExactlyInAnyOrder(
                "register_income", "register_expense");
    }

    @Test
    void queryToolsHaveNoAccessToTheWriteUseCase() {
        Class<?>[] params = FinancialQueryTools.class.getConstructors()[0].getParameterTypes();
        assertThat(Arrays.asList(params)).doesNotContain(RegisterTransactionUseCase.class);
    }

    private static Set<String> toolNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
                .map(m -> m.getAnnotation(Tool.class))
                .filter(Objects::nonNull)
                .map(Tool::name)
                .collect(Collectors.toSet());
    }
}
