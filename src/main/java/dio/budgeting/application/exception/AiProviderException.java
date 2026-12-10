package dio.budgeting.application.exception;

/** Falha ao falar com o provedor de IA (rede, quota, credenciais, resposta inválida...). */
public class AiProviderException extends RuntimeException {

    public AiProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
