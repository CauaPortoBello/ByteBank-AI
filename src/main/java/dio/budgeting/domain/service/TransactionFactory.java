package dio.budgeting.domain.service;

import dio.budgeting.domain.exception.DomainValidationException;
import dio.budgeting.domain.model.Category;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionDraft;
import dio.budgeting.domain.model.TransactionId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Validação financeira CENTRALIZADA. Toda transação (vinda da API REST, da IA ou de
 * qualquer outro adaptador) passa por aqui antes de ser persistida. Reúne todas as
 * violações em uma única exceção.
 */
public class TransactionFactory {

    public static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999.99");
    public static final LocalDate MIN_DATE = LocalDate.of(2000, 1, 1);
    public static final int MAX_DESCRIPTION_LENGTH = 255;

    public Transaction create(TransactionDraft draft, LocalDate today, Instant now) {
        if (draft == null) {
            throw new DomainValidationException("Os dados da transação são obrigatórios.");
        }
        List<String> violations = new ArrayList<>();

        String description = sanitize(draft.description());
        if (description.isEmpty()) {
            violations.add("A descrição é obrigatória.");
        } else if (description.length() > MAX_DESCRIPTION_LENGTH) {
            violations.add("A descrição deve ter no máximo " + MAX_DESCRIPTION_LENGTH + " caracteres.");
        }

        BigDecimal amount = draft.amount();
        if (amount == null) {
            violations.add("O valor é obrigatório.");
        } else if (amount.signum() <= 0) {
            violations.add("O valor deve ser maior que zero.");
        } else {
            if (amount.stripTrailingZeros().scale() > 2) {
                violations.add("O valor deve ter no máximo 2 casas decimais.");
            }
            if (amount.compareTo(MAX_AMOUNT) > 0) {
                violations.add("O valor excede o limite permitido de " + MAX_AMOUNT.toPlainString() + ".");
            }
        }

        if (draft.type() == null) {
            violations.add("O tipo é obrigatório (RECEITA ou DESPESA).");
        }

        Category category = null;
        try {
            category = new Category(draft.category());
        } catch (DomainValidationException e) {
            violations.addAll(e.violations());
        }

        LocalDate date = draft.date() == null ? today : draft.date();
        if (date.isAfter(today)) {
            violations.add("A data não pode estar no futuro.");
        }
        if (date.isBefore(MIN_DATE)) {
            violations.add("A data não pode ser anterior a " + MIN_DATE + ".");
        }

        if (!violations.isEmpty()) {
            throw new DomainValidationException(violations);
        }
        return new Transaction(TransactionId.newId(), description, amount, draft.type(), category, date, now);
    }

    private static String sanitize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").strip();
    }
}
