package dio.budgeting.infrastructure.http.controller;

import dio.budgeting.application.service.AssistantCommandService;
import dio.budgeting.infrastructure.http.dto.AssistantDtos.ChatRequest;
import dio.budgeting.infrastructure.http.dto.AssistantDtos.ChatResponse;
import dio.budgeting.infrastructure.http.dto.AssistantDtos.StatusResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assistant")
@Tag(name = "Assistente de IA", description = "Comandos financeiros em linguagem natural (texto)")
public class AssistantController {

    private final AssistantCommandService service;

    public AssistantController(AssistantCommandService service) {
        this.service = service;
    }

    @GetMapping("/status")
    @Operation(summary = "Informa se o assistente está em modo real (OpenAI) ou simulado")
    public StatusResponse status() {
        return StatusResponse.of(service.mode());
    }

    @PostMapping("/chat")
    @Operation(summary = "Envia um comando em texto e recebe a resposta em texto")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return ChatResponse.from(service.chat(request.message(), false));
    }

    @PostMapping("/chat/speech")
    @Operation(summary = "Envia um comando em texto e recebe a resposta em ÁUDIO (MP3 no modo real)")
    public ResponseEntity<byte[]> chatSpeech(@Valid @RequestBody ChatRequest request) {
        return AudioResponses.of(service.chat(request.message(), true));
    }
}
