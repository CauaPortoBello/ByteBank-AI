package dio.budgeting.domain.exception;

import java.util.List;

/** Violação de regra de negócio/validação financeira. Pode carregar várias violações de uma vez. */
public class DomainValidationException extends RuntimeException {

    private final List<String> violations;

    public DomainValidationException(String message) {
        super(message);
        this.violations = List.of(message);
    }

    public DomainValidationException(List<String> violations) {
        super(String.join(" ", violations));
        this.violations = List.copyOf(violations);
    }

    public List<String> violations() {
        return violations;
    }
}
