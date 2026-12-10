package dio.budgeting.infrastructure.ai.tools;

/**
 * Envelope devolvido ao modelo por TODAS as ferramentas. Erros viram {@code success=false}
 * com mensagem controlada (nunca stack traces ou detalhes internos).
 */
public record ToolResult(boolean success, String message, Object data) {

    public static ToolResult ok(String message, Object data) {
        return new ToolResult(true, message, data);
    }

    public static ToolResult error(String message) {
        return new ToolResult(false, message, null);
    }
}
