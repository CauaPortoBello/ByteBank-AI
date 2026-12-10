package dio.budgeting.application.port;

public interface SpeechToText {

    String transcribe(AudioInput audio);
}
