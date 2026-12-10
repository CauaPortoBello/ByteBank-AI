package dio.budgeting.application;

import dio.budgeting.application.usecase.RegisterTransactionUseCase;
import dio.budgeting.domain.exception.DomainValidationException;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.domain.repository.TransactionRepository;
import dio.budgeting.domain.service.TransactionFactory;
import dio.budgeting.support.TestClock;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegisterTransactionUseCaseTest {

    private final TransactionRepository repository = Mockito.mock(TransactionRepository.class);
    private final RegisterTransactionUseCase useCase =
            new RegisterTransactionUseCase(repository, new TransactionFactory(), TestClock.FIXED);

    private RegisterTransactionUseCase.Command command(String amount, TransactionType type, String date) {
        return new RegisterTransactionUseCase.Command("Teste", amount == null ? null : new BigDecimal(amount), type,
                "Alimentação", date == null ? null : LocalDate.parse(date));
    }

    @Test
    void registersExpenseAndPersistsIt() {
        when(repository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        Transaction saved = useCase.execute(command("85", TransactionType.DESPESA, null));

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(repository).save(captor.capture());
        Transaction persisted = captor.getValue();
        assertThat(persisted).isEqualTo(saved);
        assertThat(persisted.type()).isEqualTo(TransactionType.DESPESA);
        assertThat(persisted.amount()).isEqualByComparingTo("85.00");
        assertThat(persisted.date()).isEqualTo(TestClock.TODAY);
        assertThat(persisted.createdAt()).isEqualTo(TestClock.FIXED.instant());
    }

    @Test
    void registersIncomeWithExplicitDate() {
        when(repository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        Transaction saved = useCase.execute(command("2500", TransactionType.RECEITA, "2026-12-01"));

        assertThat(saved.type()).isEqualTo(TransactionType.RECEITA);
        assertThat(saved.date()).isEqualTo(LocalDate.of(2026, 12, 1));
    }

    @Test
    void doesNotPersistInvalidTransactions() {
        assertThatThrownBy(() -> useCase.execute(command("-5", TransactionType.DESPESA, null)))
                .isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> useCase.execute(command(null, TransactionType.DESPESA, null)))
                .isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> useCase.execute(command("10", null, null)))
                .isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> useCase.execute(command("10", TransactionType.DESPESA, "2026-12-10")))
                .isInstanceOf(DomainValidationException.class).hasMessageContaining("futuro");

        verify(repository, never()).save(any(Transaction.class));
    }
}
