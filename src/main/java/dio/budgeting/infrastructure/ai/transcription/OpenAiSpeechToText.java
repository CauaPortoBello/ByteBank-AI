package dio.budgeting.infrastructure.ai.transcription;

import dio.budgeting.application.exception.TranscriptionException;
import dio.budgeting.application.port.AudioInput;
import dio.budgeting.application.port.SpeechToText;
import org.springframework.ai.audio.transcription.AudioTranscriptionPrompt;
import org.springframework.ai.audio.transcription.AudioTranscriptionResponse;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

/** Transcrição real via Spring AI {@link TranscriptionModel} (OpenAI Whisper por padrão). */
public class OpenAiSpeechToText implements SpeechToText {

    private final TranscriptionModel model;

    public OpenAiSpeechToText(TranscriptionModel model) {
        this.model = model;
    }

    @Override
    public String transcribe(AudioInput audio) {
        String filename = audio.filename() == null ? "audio" : audio.filename();
        Resource resource = new ByteArrayResource(audio.content()) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
        try {
            AudioTranscriptionResponse response = model.call(new AudioTranscriptionPrompt(resource));
            return response.getResult().getOutput();
        } catch (RuntimeException e) {
            throw new TranscriptionException("Falha ao transcrever o áudio no provedor de IA.", e);
        }
    }
}
