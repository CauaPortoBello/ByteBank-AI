package dio.budgeting.infrastructure.ai.transcription;

import dio.budgeting.application.exception.InvalidRequestException;
import dio.budgeting.application.port.AudioInput;
import dio.budgeting.application.port.SpeechToText;

/**
 * TRANSCRIÇÃO SIMULADA: nenhum reconhecimento de fala é executado. O cliente informa, no campo
 * {@code simulatedTranscript}, o texto que o áudio "representaria".
 */
public class SimulatedSpeechToText implements SpeechToText {

    @Override
    public String transcribe(AudioInput audio) {
        String hint = audio.transcriptHint();
        if (hint == null || hint.isBlank()) {
            throw new InvalidRequestException("Modo simulado: nenhuma transcrição real é executada. "
                    + "Informe o texto do áudio no campo 'simulatedTranscript' ou configure OPENAI_API_KEY.");
        }
        return hint;
    }
}
