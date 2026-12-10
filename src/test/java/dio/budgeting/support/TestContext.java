package dio.budgeting.support;

import dio.budgeting.application.service.PeriodResolver;
import dio.budgeting.application.usecase.GetBalanceUseCase;
import dio.budgeting.application.usecase.GetFinancialSummaryUseCase;
import dio.budgeting.application.usecase.GetRecentTransactionsUseCase;
import dio.budgeting.application.usecase.GetTotalsUseCase;
import dio.budgeting.application.usecase.GetTransactionHistoryUseCase;
import dio.budgeting.application.usecase.GetTransactionUseCase;
import dio.budgeting.application.usecase.ListTransactionsUseCase;
import dio.budgeting.application.usecase.RegisterTransactionUseCase;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.service.TransactionFactory;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Monta o núcleo (casos de uso reais + repositório em memória + relógio fixo) para os testes. */
public class TestContext {

    public final InMemoryTransactionRepository repository = new InMemoryTransactionRepository();
    public final RegisterTransactionUseCase register =
            new RegisterTransactionUseCase(repository, new TransactionFactory(), TestClock.FIXED);
    public final GetTransactionUseCase getTransaction = new GetTransactionUseCase(repository);
    public final ListTransactionsUseCase list = new ListTransactionsUseCase(repository);
    public final GetRecentTransactionsUseCase recent = new GetRecentTransactionsUseCase(repository);
    public final GetBalanceUseCase balance = new GetBalanceUseCase(repository);
    public final GetTotalsUseCase totals = new GetTotalsUseCase(repository);
    public final GetFinancialSummaryUseCase summary = new GetFinancialSummaryUseCase(repository);
    public final GetTransactionHistoryUseCase history = new GetTransactionHistoryUseCase(repository);
    public final PeriodResolver periods = new PeriodResolver(TestClock.FIXED);

    public void add(TransactionType type, String amount, String category, String date) {
        register.execute(new RegisterTransactionUseCase.Command(
                category + " " + amount, new BigDecimal(amount), type, category, LocalDate.parse(date)));
    }

    /** Massa de dados padrão usada em vários testes. */
    public TestContext withSampleData() {
        add(TransactionType.RECEITA, "2500.00", "Salário", "2026-12-01");
        add(TransactionType.DESPESA, "50.00", "Alimentação", "2026-12-05");
        add(TransactionType.DESPESA, "85.00", "alimentacao", "2026-12-09");
        add(TransactionType.DESPESA, "30.00", "Transporte", "2026-11-20");
        add(TransactionType.RECEITA, "100.00", "Freelance", "2026-11-15");
        return this;
    }
}
