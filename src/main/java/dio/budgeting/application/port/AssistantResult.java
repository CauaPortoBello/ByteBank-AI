package dio.budgeting.application.port;

/** Resultado de um comando (texto ou voz). {@code transcript} é nulo em comandos de texto; {@code speech} é nulo se não solicitado. */
public record AssistantResult(String transcript, String reply, AiMode mode, SpeechAudio speech) {
}
