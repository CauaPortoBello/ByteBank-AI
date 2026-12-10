package dio.budgeting.infrastructure.http.controller;

import dio.budgeting.application.usecase.GetTransactionUseCase;
import dio.budgeting.application.usecase.ListTransactionsUseCase;
import dio.budgeting.application.usecase.RegisterTransactionUseCase;
import dio.budgeting.domain.model.Category;
import dio.budgeting.domain.model.DateRange;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionFilter;
import dio.budgeting.domain.model.TransactionId;
import dio.budgeting.domain.model.TransactionType;
import dio.budgeting.infrastructure.http.dto.CreateTransactionRequest;
import dio.budgeting.infrastructure.http.dto.PageResponse;
import dio.budgeting.infrastructure.http.dto.TransactionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;

/** Transações financeiras. Sem regras de negócio: apenas traduz HTTP <-> casos de uso. */
@RestController
@RequestMapping("/api/v1/transactions")
@Validated
@Tag(name = "Transações", description = "Cadastro e consulta de receitas e despesas")
public class TransactionController {

    private final RegisterTransactionUseCase register;
    private final GetTransactionUseCase getTransaction;
    private final ListTransactionsUseCase listTransactions;

    public TransactionController(RegisterTransactionUseCase register,
                                 GetTransactionUseCase getTransaction,
                                 ListTransactionsUseCase listTransactions) {
        this.register = register;
        this.getTransaction = getTransaction;
        this.listTransactions = listTransactions;
    }

    @PostMapping
    @Operation(summary = "Registra uma receita ou despesa")
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody CreateTransactionRequest request) {
        Transaction saved = register.execute(new RegisterTransactionUseCase.Command(
                request.description(), request.amount(), TransactionType.parse(request.type()),
                request.category(), request.date()));
        return ResponseEntity.created(URI.create("/api/v1/transactions/" + saved.id()))
                .body(TransactionResponse.from(saved));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta uma transação por ID")
    public TransactionResponse getById(@PathVariable String id) {
        return TransactionResponse.from(getTransaction.execute(TransactionId.from(id)));
    }

    @GetMapping
    @Operation(summary = "Lista transações (mais recentes primeiro) com filtros por tipo, categoria e período")
    public PageResponse<TransactionResponse> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        TransactionFilter filter = new TransactionFilter(
                type == null || type.isBlank() ? null : TransactionType.parse(type),
                category == null || category.isBlank() ? null : new Category(category),
                DateRange.of(from, to));
        return PageResponse.from(listTransactions.execute(filter, page, size), TransactionResponse::from);
    }
}
