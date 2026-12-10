package dio.budgeting.infrastructure.ai.speech;

import dio.budgeting.application.exception.AiProviderException;
import dio.budgeting.application.port.SpeechAudio;
import dio.budgeting.application.port.TextToSpeech;
import org.springframework.ai.audio.tts.TextToSpeechModel;

/** Síntese de voz real via Spring AI {@link TextToSpeechModel}; formato MP3 (spring.ai.openai.audio.speech). */
public class OpenAiTextToSpeech implements TextToSpeech {

    private final TextToSpeechModel model;

    public OpenAiTextToSpeech(TextToSpeechModel model) {
        this.model = model;
    }

    @Override
    public SpeechAudio synthesize(String text) {
        byte[] audio;
        try {
            audio = model.call(text);
        } catch (RuntimeException e) {
            throw new AiProviderException("Falha ao gerar a resposta em voz no provedor de IA.", e);
        }
        if (audio == null || audio.length == 0) {
            throw new AiProviderException("O provedor de IA retornou um áudio vazio.", null);
        }
        return new SpeechAudio(audio, "audio/mpeg", "mp3");
    }
}
