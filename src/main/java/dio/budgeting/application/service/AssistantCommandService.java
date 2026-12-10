package dio.budgeting.application.service;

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

/**
 * Orquestra os fluxos do assistente:
 * texto -> assistente -> (voz opcional)
 * áudio -> validação -> transcrição -> assistente -> (voz opcional)
 */
public class AssistantCommandService {

    static final int MAX_SPEECH_CHARS = 4000;

    private final FinancialAssistant assistant;
    private final SpeechToText speechToText;
    private final TextToSpeech textToSpeech;
    private final AudioValidator audioValidator;
    private final int maxMessageLength;

    public AssistantCommandService(FinancialAssistant assistant,
                                   SpeechToText speechToText,
                                   TextToSpeech textToSpeech,
                                   AudioValidator audioValidator,
                                   int maxMessageLength) {
        this.assistant = assistant;
        this.speechToText = speechToText;
        this.textToSpeech = textToSpeech;
        this.audioValidator = audioValidator;
        this.maxMessageLength = maxMessageLength;
    }

    public AiMode mode() {
        return assistant.mode();
    }

    public AssistantResult chat(String message, boolean withSpeech) {
        String clean = validateMessage(message);
        AssistantAnswer answer = assistant.ask(clean);
        return new AssistantResult(null, answer.text(), answer.mode(), speechFor(answer.text(), withSpeech));
    }

    public AssistantResult voice(AudioInput audio, boolean withSpeech) {
        audioValidator.validate(audio);
        String transcript = speechToText.transcribe(audio);
        if (transcript == null || transcript.isBlank()) {
            throw new TranscriptionException("Não foi possível entender o áudio: a transcrição veio vazia.", null);
        }
        String clean = validateMessage(transcript);
        AssistantAnswer answer = assistant.ask(clean);
        return new AssistantResult(clean, answer.text(), answer.mode(), speechFor(answer.text(), withSpeech));
    }

    private SpeechAudio speechFor(String text, boolean withSpeech) {
        if (!withSpeech) {
            return null;
        }
        String spoken = text.length() > MAX_SPEECH_CHARS ? text.substring(0, MAX_SPEECH_CHARS) : text;
        return textToSpeech.synthesize(spoken);
    }

    private String validateMessage(String message) {
        if (message == null || message.isBlank()) {
            throw new InvalidRequestException("A mensagem não pode ser vazia.");
        }
        String clean = message.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").strip();
        if (clean.length() > maxMessageLength) {
            throw new InvalidRequestException("A mensagem excede o limite de " + maxMessageLength + " caracteres.");
        }
        return clean;
    }
}
