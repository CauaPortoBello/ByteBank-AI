package dio.budgeting.infrastructure.ai;

import dio.budgeting.application.exception.InvalidRequestException;
import dio.budgeting.application.port.AudioInput;
import dio.budgeting.application.port.SpeechAudio;
import dio.budgeting.application.service.AudioValidator;
import dio.budgeting.infrastructure.ai.speech.SimulatedTextToSpeech;
import dio.budgeting.infrastructure.ai.transcription.SimulatedSpeechToText;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimulatedVoiceServicesTest {

    @Test
    void simulatedTranscriptionReturnsOnlyTheInformedHint() {
        SimulatedSpeechToText stt = new SimulatedSpeechToText();
        AudioInput audio = new AudioInput("voz.wav", "audio/wav", new byte[] {1}, "Quanto gastei este mês?");

        assertThat(stt.transcribe(audio)).isEqualTo("Quanto gastei este mês?");
    }

    @Test
    void simulatedTranscriptionNeverInventsText() {
        SimulatedSpeechToText stt = new SimulatedSpeechToText();
        AudioInput audio = new AudioInput("voz.wav", "audio/wav", new byte[] {1}, "  ");

        assertThatThrownBy(() -> stt.transcribe(audio))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("simulatedTranscript");
    }

    @Test
    void simulatedSpeechIsAValidWavPlaceholder() {
        SpeechAudio audio = new SimulatedTextToSpeech().synthesize("qualquer texto");

        assertThat(audio.contentType()).isEqualTo("audio/wav");
        assertThat(audio.fileExtension()).isEqualTo("wav");
        assertThat(audio.content().length).isGreaterThan(44);
        assertThat(new String(audio.content(), 0, 4, StandardCharsets.US_ASCII)).isEqualTo("RIFF");
        assertThat(new String(audio.content(), 8, 4, StandardCharsets.US_ASCII)).isEqualTo("WAVE");
        // O arquivo gerado passa na mesma validação de áudio usada na entrada.
        assertThatCode(() -> new AudioValidator(1_000_000, AudioValidator.DEFAULT_EXTENSIONS)
                .validate(new AudioInput("resposta.wav", "audio/wav", audio.content(), null))).doesNotThrowAnyException();
    }
}
