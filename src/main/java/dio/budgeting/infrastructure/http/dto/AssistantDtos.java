package dio.budgeting.infrastructure.http.dto;

import dio.budgeting.application.port.AiMode;
import dio.budgeting.application.port.AssistantResult;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** DTOs do assistente de IA. */
public final class AssistantDtos {

    private AssistantDtos() {
    }

    public record ChatRequest(
            @Schema(example = "Gastei 50 reais com alimentação.")
            @NotBlank(message = "A mensagem é obrigatória.")
            @Size(max = 500, message = "A mensagem deve ter no máximo 500 caracteres.")
            String message) {
    }

    public record ChatResponse(String reply, AiMode mode, boolean simulated) {
        public static ChatResponse from(AssistantResult r) {
            return new ChatResponse(r.reply(), r.mode(), r.mode() == AiMode.SIMULATED);
        }
    }

    public record AudioChatResponse(String transcript, String reply, AiMode mode, boolean simulated) {
        public static AudioChatResponse from(AssistantResult r) {
            return new AudioChatResponse(r.transcript(), r.reply(), r.mode(), r.mode() == AiMode.SIMULATED);
        }
    }

    public record StatusResponse(AiMode mode, boolean simulated, String description) {
        public static StatusResponse of(AiMode mode) {
            return new StatusResponse(mode, mode == AiMode.SIMULATED, mode == AiMode.SIMULATED
                    ? "Serviços SIMULADOS: nenhuma IA real é executada."
                    : "Provedor de IA real (OpenAI) via Spring AI.");
        }
    }
}
