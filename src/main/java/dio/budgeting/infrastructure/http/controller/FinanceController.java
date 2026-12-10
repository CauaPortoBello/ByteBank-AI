package dio.budgeting.infrastructure.http.controller;

import dio.budgeting.application.service.PeriodPreset;
import dio.budgeting.application.service.PeriodResolver;
import dio.budgeting.application.usecase.GetBalanceUseCase;
import dio.budgeting.application.usecase.GetFinancialSummaryUseCase;
import dio.budgeting.application.usecase.GetTotalsUseCase;
import dio.budgeting.application.usecase.GetTransactionHistoryUseCase;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.infrastructure.http.dto.FinanceResponses.BalanceResponse;
import dio.budgeting.infrastructure.http.dto.FinanceResponses.MonthlyHistoryResponse;
import dio.budgeting.infrastructure.http.dto.FinanceResponses.SummaryResponse;
import dio.budgeting.infrastructure.http.dto.FinanceResponses.TotalsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Saldo, totais, resumo e histórico. Períodos: {@code period} (preset) ou {@code from}/{@code to}. */
@RestController
@RequestMapping("/api/v1/finance")
@Tag(name = "Resumos financeiros", description = "Saldo, totais por tipo/categoria, resumo e histórico mensal")
public class FinanceController {

    private static final String PERIOD_HELP =
            "TODAY, YESTERDAY, THIS_WEEK, LAST_7_DAYS, THIS_MONTH, LAST_MONTH, THIS_YEAR ou ALL_TIME. "
                    + "Se 'from'/'to' forem informados, têm prioridade.";

    private final GetBalanceUseCase getBalance;
    private final GetTotalsUseCase getTotals;
    private final GetFinancialSummaryUseCase getSummary;
    private final GetTransactionHistoryUseCase getHistory;
    private final PeriodResolver periods;

    public FinanceController(GetBalanceUseCase getBalance,
                             GetTotalsUseCase getTotals,
                             GetFinancialSummaryUseCase getSummary,
                             GetTransactionHistoryUseCase getHistory,
                             PeriodResolver periods) {
        this.getBalance = getBalance;
        this.getTotals = getTotals;
        this.getSummary = getSummary;
        this.getHistory = getHistory;
        this.periods = periods;
    }

    @GetMapping("/balance")
    @Operation(summary = "Saldo (receitas - despesas) do período; sem período = saldo acumulado")
    public BalanceResponse balance(
            @Parameter(description = PERIOD_HELP) @RequestParam(required = false) String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return BalanceResponse.from(getBalance.execute(range(period, from, to)));
    }

    @GetMapping("/totals")
    @Operation(summary = "Soma de receitas ou despesas, opcionalmente por categoria e período")
    public TotalsResponse totals(
            @Parameter(description = "RECEITA ou DESPESA") @RequestParam String type,
            @RequestParam(required = false) String category,
            @Parameter(description = PERIOD_HELP) @RequestParam(required = false) String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return TotalsResponse.from(getTotals.execute(TransactionType.parse(type), category, range(period, from, to)));
    }

    @GetMapping("/summary")
    @Operation(summary = "Resumo financeiro: receitas, despesas, saldo e totais por categoria")
    public SummaryResponse summary(
            @Parameter(description = PERIOD_HELP) @RequestParam(required = false) String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return SummaryResponse.from(getSummary.execute(range(period, from, to)));
    }

    @GetMapping("/history")
    @Operation(summary = "Histórico de movimentações agrupado por mês (mais recente primeiro)")
    public List<MonthlyHistoryResponse> history(
            @Parameter(description = PERIOD_HELP) @RequestParam(required = false) String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return getHistory.execute(range(period, from, to)).stream().map(MonthlyHistoryResponse::from).toList();
    }

    private DateRange range(String period, LocalDate from, LocalDate to) {
        return periods.resolve(PeriodPreset.parse(period), from, to, PeriodPreset.ALL_TIME);
    }
}
