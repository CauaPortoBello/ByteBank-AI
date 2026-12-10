package dio.budgeting.domain.model;

import dio.budgeting.domain.exception.DomainValidationException;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Categoria financeira. O nome é normalizado (espaços e capitalização) e possui uma
 * chave sem acentos/maiúsculas ({@link #key()}) usada nas consultas: "Alimentação" e
 * "alimentacao" são a mesma categoria.
 */
public record Category(String name) {

    public static final int MAX_LENGTH = 60;

    public Category {
        if (name == null) {
            throw new DomainValidationException("A categoria é obrigatória.");
        }
        String cleaned = name.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").strip();
        if (cleaned.isEmpty()) {
            throw new DomainValidationException("A categoria é obrigatória.");
        }
        if (cleaned.length() > MAX_LENGTH) {
            throw new DomainValidationException("A categoria deve ter no máximo " + MAX_LENGTH + " caracteres.");
        }
        String lower = cleaned.toLowerCase(Locale.ROOT);
        name = lower.substring(0, 1).toUpperCase(Locale.ROOT) + lower.substring(1);
    }

    public String key() {
        return keyOf(name);
    }

    public static String keyOf(String raw) {
        String decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
