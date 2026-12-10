package dio.budgeting.infrastructure.ai.tools;

import dio.budgeting.application.service.PeriodPreset;
import dio.budgeting.application.service.PeriodResolver;
import dio.budgeting.application.usecase.GetBalanceUseCase;
import dio.budgeting.application.usecase.GetFinancialSummaryUseCase;
import dio.budgeting.application.usecase.GetRecentTransactionsUseCase;
import dio.budgeting.application.usecase.GetTotalsUseCase;
import dio.budgeting.domain.exception.DomainValidationException;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.infrastructure.ai.tools.ToolViews.BalanceView;
import dio.budgeting.infrastructure.ai.tools.ToolViews.SummaryView;
import dio.budgeting.infrastructure.ai.tools.ToolViews.TotalsView;
import dio.budgeting.infrastructure.ai.tools.ToolViews.TransactionListView;
import dio.budgeting.infrastructure.ai.tools.ToolViews.TransactionView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.List;

/**
 * Ferramentas SOMENTE-LEITURA expostas ao modelo. Cada método delega a um caso de uso;
 * nenhuma delas altera dados nem toca no banco diretamente.
 */
public class FinancialQueryTools {

    private static final Logger log = LoggerFactory.getLogger(FinancialQueryTools.class);

    static final String PERIOD_DESC = "Período pré-definido calculado pela aplicação: TODAY, YESTERDAY, THIS_WEEK, "
            + "LAST_7_DAYS, THIS_MONTH, LAST_MONTH, THIS_YEAR ou ALL_TIME. Omitido equivale a ALL_TIME.";
    static final String START_DESC = "Data inicial no formato yyyy-MM-dd. Use apenas se o usuário citar datas "
            + "específicas; tem prioridade sobre 'period'.";
    static final String END_DESC = "Data final no formato yyyy-MM-dd. Use apenas se o usuário citar datas "
            + "específicas; tem prioridade sobre 'period'.";
    static final String CATEGORY_DESC = "Categoria a filtrar (ex.: Alimentação, Transporte). Omitido = todas as categorias.";

    private final GetBalanceUseCase getBalance;
    private final GetTotalsUseCase getTotals;
    private final GetFinancialSummaryUseCase getSummary;
    private final GetRecentTransactionsUseCase getRecent;
    private final PeriodResolver periods;

    public FinancialQueryTools(GetBalanceUseCase getBalance,
                               GetTotalsUseCase getTotals,
                               GetFinancialSummaryUseCase getSummary,
                               GetRecentTransactionsUseCase getRecent,
                               PeriodResolver periods) {
        this.getBalance = getBalance;
        this.getTotals = getTotals;
        this.getSummary = getSummary;
        this.getRecent = getRecent;
        this.periods = periods;
    }

    @Tool(name = "get_balance",
            description = "Consulta o saldo (total de receitas menos total de despesas) calculado pelo sistema. "
                    + "Sem período informado retorna o saldo acumulado de todo o histórico.")
    public ToolResult getBalance(
            @ToolParam(description = PERIOD_DESC, required = false) String period,
            @ToolParam(description = START_DESC, required = false) String startDate,
            @ToolParam(description = END_DESC, required = false) String endDate) {
        return guarded("get_balance", () -> {
            DateRange range = periods.resolve(period, startDate, endDate, PeriodPreset.ALL_TIME);
            return ToolResult.ok("Saldo calculado.", BalanceView.from(getBalance.execute(range)));
        });
    }

    @Tool(name = "get_expenses",
            description = "Consulta o total de DESPESAS, opcionalmente de uma categoria e/ou período. "
                    + "Sem categoria, retorna também o total por categoria.")
    public ToolResult getExpenses(
            @ToolParam(description = CATEGORY_DESC, required = false) String category,
            @ToolParam(description = PERIOD_DESC, required = false) String period,
            @ToolParam(description = START_DESC, required = false) String startDate,
            @ToolParam(description = END_DESC, required = false) String endDate) {
        return totals("get_expenses", TransactionType.DESPESA, category, period, startDate, endDate);
    }

    @Tool(name = "get_income",
            description = "Consulta o total de RECEITAS, opcionalmente de uma categoria e/ou período. "
                    + "Sem categoria, retorna também o total por categoria.")
    public ToolResult getIncome(
            @ToolParam(description = CATEGORY_DESC, required = false) String category,
            @ToolParam(description = PERIOD_DESC, required = false) String period,
            @ToolParam(description = START_DESC, required = false) String startDate,
            @ToolParam(description = END_DESC, required = false) String endDate) {
        return totals("get_income", TransactionType.RECEITA, category, period, startDate, endDate);
    }

    @Tool(name = "list_recent_transactions",
            description = "Lista as últimas movimentações (mais recentes primeiro), de 1 a 50 itens (padrão 5).")
    public ToolResult listRecentTransactions(
            @ToolParam(description = "Quantidade de itens (1 a 50). Padrão 5.", required = false) Integer limit,
            @ToolParam(description = "Tipo: RECEITA ou DESPESA. Omitido = ambos.", required = false) String type,
            @ToolParam(description = CATEGORY_DESC, required = false) String category) {
        return guarded("list_recent_transactions", () -> {
            TransactionType parsedType = type == null || type.isBlank() ? null : TransactionType.parse(type);
            List<TransactionView> views = getRecent.execute(limit, parsedType, category).stream()
                    .map(TransactionView::from).toList();
            return ToolResult.ok(views.isEmpty() ? "Nenhuma movimentação encontrada." : "Movimentações listadas.",
                    new TransactionListView(views.size(), views));
        });
    }

    @Tool(name = "get_financial_summary",
            description = "Consulta o resumo financeiro: receitas, despesas, saldo, quantidade de transações e "
                    + "totais por categoria, para o período informado.")
    public ToolResult getFinancialSummary(
            @ToolParam(description = PERIOD_DESC, required = false) String period,
            @ToolParam(description = START_DESC, required = false) String startDate,
            @ToolParam(description = END_DESC, required = false) String endDate) {
        return guarded("get_financial_summary", () -> {
            DateRange range = periods.resolve(period, startDate, endDate, PeriodPreset.ALL_TIME);
            return ToolResult.ok("Resumo calculado.", SummaryView.from(getSummary.execute(range)));
        });
    }

    private ToolResult totals(String tool, TransactionType type, String category, String period,
                              String startDate, String endDate) {
        return guarded(tool, () -> {
            DateRange range = periods.resolve(period, startDate, endDate, PeriodPreset.ALL_TIME);
            return ToolResult.ok("Total calculado.", TotalsView.from(getTotals.execute(type, category, range)));
        });
    }

    private ToolResult guarded(String tool, java.util.function.Supplier<ToolResult> action) {
        try {
            return action.get();
        } catch (DomainValidationException e) {
            return ToolResult.error(e.getMessage());
        } catch (RuntimeException e) {
            log.warn("Falha inesperada na ferramenta {}: {}", tool, e.getClass().getSimpleName());
            return ToolResult.error("Falha ao consultar os dados financeiros.");
        }
    }
}
