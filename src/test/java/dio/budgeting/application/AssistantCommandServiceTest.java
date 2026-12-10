package dio.budgeting.application;

import dio.budgeting.application.exception.AudioValidationException;
import dio.budgeting.application.exception.InvalidRequestException;
import dio.budgeting.application.exception.TranscriptionException;
import dio.budgeting.application.port.AiMode;
import dio.budgeting.application.port.AssistantAnswer;
import dio.budgeting.application.port.AssistantResult;
import dio.budgeting.application.port.AudioInput;
import dio.budgeting.application.port.FinancialAssistant;
import dio.budgeting.application.port.SpeechAudio;
import dio.budgeting.application.port.SpeechToText;
import dio.budgeting.application.port.TextToSpeech;
import dio.budgeting.application.service.AssistantCommandService;
import dio.budgeting.application.service.AudioValidator;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/** Orquestração dos fluxos de texto e de voz com todos os provedores SIMULADOS por mocks. */
class AssistantCommandServiceTest {

    private final FinancialAssistant assistant = Mockito.mock(FinancialAssistant.class);
    private final SpeechToText speechToText = Mockito.mock(SpeechToText.class);
    private final TextToSpeech textToSpeech = Mockito.mock(TextToSpeech.class);
    private final AssistantCommandService service = new AssistantCommandService(
            assistant, speechToText, textToSpeech, new AudioValidator(4096, AudioValidator.DEFAULT_EXTENSIONS), 100);

    private static AudioInput wavAudio() {
        byte[] b = new byte[64];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, b, 0, 4);
        System.arraycopy("WAVE".getBytes(StandardCharsets.US_ASCII), 0, b, 8, 4);
        return new AudioInput("voz.wav", "audio/wav", b, null);
    }

    @Test
    void textFlowReturnsReplyWithoutSpeechByDefault() {
        when(assistant.ask("Quanto gastei este mês?")).thenReturn(new AssistantAnswer("Você gastou R$ 10,00.", AiMode.OPENAI));

        AssistantResult result = service.chat("  Quanto gastei   este mês?  ", false);

        assertThat(result.reply()).isEqualTo("Você gastou R$ 10,00.");
        assertThat(result.transcript()).isNull();
        assertThat(result.speech()).isNull();
        assertThat(result.mode()).isEqualTo(AiMode.OPENAI);
        verify(textToSpeech, never()).synthesize(anyString());
    }

    @Test
    void textFlowCanReturnSpeech() {
        when(assistant.ask(anyString())).thenReturn(new AssistantAnswer("Saldo de R$ 5,00.", AiMode.OPENAI));
        SpeechAudio audio = new SpeechAudio(new byte[] {1, 2, 3}, "audio/mpeg", "mp3");
        when(textToSpeech.synthesize("Saldo de R$ 5,00.")).thenReturn(audio);

        AssistantResult result = service.chat("saldo", true);

        assertThat(result.speech()).isSameAs(audio);
    }

    @Test
    void rejectsBlankAndTooLongMessagesBeforeCallingTheProvider() {
        assertThatThrownBy(() -> service.chat("   ", false)).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.chat(null, false)).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.chat("x".repeat(101), false))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("100");
        verifyNoMoreInteractions(assistant);
    }

    @Test
    void voiceFlowRunsValidateTranscribeAssistantSpeechInOrder() {
        AudioInput audio = wavAudio();
        when(speechToText.transcribe(audio)).thenReturn("Gastei 50 reais com alimentação");
        when(assistant.ask("Gastei 50 reais com alimentação"))
                .thenReturn(new AssistantAnswer("Despesa registrada.", AiMode.OPENAI));
        SpeechAudio speech = new SpeechAudio(new byte[] {9}, "audio/mpeg", "mp3");
        when(textToSpeech.synthesize("Despesa registrada.")).thenReturn(speech);

        AssistantResult result = service.voice(audio, true);

        assertThat(result.transcript()).isEqualTo("Gastei 50 reais com alimentação");
        assertThat(result.reply()).isEqualTo("Despesa registrada.");
        assertThat(result.speech()).isSameAs(speech);
        InOrder order = inOrder(speechToText, assistant, textToSpeech);
        order.verify(speechToText).transcribe(audio);
        order.verify(assistant).ask("Gastei 50 reais com alimentação");
        order.verify(textToSpeech).synthesize("Despesa registrada.");
    }

    @Test
    void invalidAudioNeverReachesTheTranscriptionProvider() {
        AudioInput empty = new AudioInput("a.wav", "audio/wav", new byte[0], null);

        assertThatThrownBy(() -> service.voice(empty, false)).isInstanceOf(AudioValidationException.class);
        assertThatThrownBy(() -> service.voice(new AudioInput("a.txt", "text/plain", new byte[] {1}, null), false))
                .isInstanceOf(AudioValidationException.class);
        verifyNoMoreInteractions(speechToText, assistant);
    }

    @Test
    void emptyTranscriptionIsReportedAsTranscriptionError() {
        AudioInput audio = wavAudio();
        when(speechToText.transcribe(audio)).thenReturn("   ");

        assertThatThrownBy(() -> service.voice(audio, false)).isInstanceOf(TranscriptionException.class);
        verify(assistant, never()).ask(anyString());
    }

    @Test
    void providerFailuresPropagateAsTranscriptionErrors() {
        AudioInput audio = wavAudio();
        when(speechToText.transcribe(any(AudioInput.class)))
                .thenThrow(new TranscriptionException("Falha ao transcrever o áudio no provedor de IA.", new RuntimeException("boom")));

        assertThatThrownBy(() -> service.voice(audio, false))
                .isInstanceOf(TranscriptionException.class).hasMessageContaining("Falha ao transcrever");
    }

    @Test
    void exposesAssistantMode() {
        when(assistant.mode()).thenReturn(AiMode.SIMULATED);
        assertThat(service.mode()).isEqualTo(AiMode.SIMULATED);
    }
}
