package dio.budgeting.application.exception;

public class AudioValidationException extends RuntimeException {

    public enum Code {
        EMPTY_FILE,
        FILE_TOO_LARGE,
        UNSUPPORTED_FORMAT,
        INVALID_CONTENT
    }

    private final Code code;

    public AudioValidationException(Code code, String message) {
        super(message);
        this.code = code;
    }

    public Code code() {
        return code;
    }
}
