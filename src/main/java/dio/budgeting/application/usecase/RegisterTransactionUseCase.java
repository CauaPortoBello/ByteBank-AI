package dio.budgeting.application.usecase;

import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionDraft;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.repository.TransactionRepository;
import dio.budgeting.domain.service.TransactionFactory;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

/** Registra uma receita ou despesa. Usado pelo REST e pelas ferramentas de IA. */
public class RegisterTransactionUseCase {

    public record Command(String description,
                          BigDecimal amount,
                          TransactionType type,
                          String category,
                          LocalDate date) {
    }

    private final TransactionRepository repository;
    private final TransactionFactory factory;
    private final Clock clock;

    public RegisterTransactionUseCase(TransactionRepository repository, TransactionFactory factory, Clock clock) {
        this.repository = repository;
        this.factory = factory;
        this.clock = clock;
    }

    public Transaction execute(Command command) {
        TransactionDraft draft = new TransactionDraft(
                command.description(), command.amount(), command.type(), command.category(), command.date());
        Transaction transaction = factory.create(draft, LocalDate.now(clock), clock.instant());
        return repository.save(transaction);
    }
}
