package dio.budgeting.infrastructure.http.controller;

import dio.budgeting.application.exception.AudioValidationException;
import dio.budgeting.application.port.AudioInput;
import dio.budgeting.application.service.AssistantCommandService;
import dio.budgeting.infrastructure.http.dto.AssistantDtos.AudioChatResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** Fluxo de voz: áudio -> transcrição -> assistente (Tool Calling) -> resposta (texto ou áudio). */
@RestController
@RequestMapping("/api/v1/assistant/audio")
@Tag(name = "Áudio e transcrição", description = "Comandos de voz e resposta em voz")
public class AudioController {

    private final AssistantCommandService service;

    public AudioController(AssistantCommandService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Envia um áudio, transcreve, executa o comando e devolve a resposta em texto")
    public AudioChatResponse audio(
            @RequestPart("file") MultipartFile file,
            @Parameter(description = "SOMENTE modo simulado: texto que o áudio representa (nenhuma transcrição real ocorre).")
            @RequestParam(value = "simulatedTranscript", required = false) String simulatedTranscript) {
        return AudioChatResponse.from(service.voice(toInput(file, simulatedTranscript), false));
    }

    @PostMapping(value = "/speech", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Fluxo completo: áudio -> transcrição -> IA/ferramentas -> resposta em ÁUDIO (MP3 no modo real)")
    public ResponseEntity<byte[]> audioSpeech(
            @RequestPart("file") MultipartFile file,
            @Parameter(description = "SOMENTE modo simulado: texto que o áudio representa.")
            @RequestParam(value = "simulatedTranscript", required = false) String simulatedTranscript) {
        return AudioResponses.of(service.voice(toInput(file, simulatedTranscript), true));
    }

    private static AudioInput toInput(MultipartFile file, String hint) {
        try {
            return new AudioInput(file.getOriginalFilename(), file.getContentType(), file.getBytes(), hint);
        } catch (IOException e) {
            throw new AudioValidationException(AudioValidationException.Code.INVALID_CONTENT,
                    "Não foi possível ler o arquivo enviado.");
        }
    }
}
