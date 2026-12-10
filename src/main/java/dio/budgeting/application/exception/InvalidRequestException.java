package dio.budgeting.application.exception;

/** Entrada inválida do usuário que não é uma regra financeira (ex.: mensagem vazia ou longa demais). */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
