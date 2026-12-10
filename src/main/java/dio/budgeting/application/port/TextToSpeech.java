package dio.budgeting.application.port;

public interface TextToSpeech {

    SpeechAudio synthesize(String text);
}
