package dio.budgeting.application.usecase;

import dio.budgeting.domain.exception.TransactionNotFoundException;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionId;
import dio.budgeting.domain.repository.TransactionRepository;

public class GetTransactionUseCase {

    private final TransactionRepository repository;

    public GetTransactionUseCase(TransactionRepository repository) {
        this.repository = repository;
    }

    public Transaction execute(TransactionId id) {
        return repository.findById(id).orElseThrow(() -> new TransactionNotFoundException(id));
    }
}
