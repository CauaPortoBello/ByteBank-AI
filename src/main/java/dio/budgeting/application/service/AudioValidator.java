package dio.budgeting.application.service;

import dio.budgeting.application.exception.AudioValidationException;
import dio.budgeting.application.exception.AudioValidationException.Code;
import dio.budgeting.application.port.AudioInput;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Valida arquivo vazio, tamanho máximo, formato (extensão + content-type) e assinatura do conteúdo. */
public class AudioValidator {

    public static final Set<String> DEFAULT_EXTENSIONS =
            Set.of("mp3", "mp4", "mpeg", "mpga", "m4a", "wav", "webm", "ogg", "flac");

    private final long maxBytes;
    private final Set<String> allowedExtensions;

    public AudioValidator(long maxBytes, Set<String> allowedExtensions) {
        this.maxBytes = maxBytes;
        this.allowedExtensions = allowedExtensions;
    }

    public void validate(AudioInput audio) {
        if (audio == null || audio.content() == null || audio.content().length == 0) {
            throw new AudioValidationException(Code.EMPTY_FILE, "O arquivo de áudio está vazio ou não foi enviado.");
        }
        if (audio.content().length > maxBytes) {
            throw new AudioValidationException(Code.FILE_TOO_LARGE,
                    "O arquivo excede o tamanho máximo de " + (maxBytes / 1024 / 1024) + " MB.");
        }
        String extension = extensionOf(audio.filename());
        if (extension == null || !allowedExtensions.contains(extension)) {
            throw new AudioValidationException(Code.UNSUPPORTED_FORMAT,
                    "Formato de áudio não suportado. Formatos aceitos: " + new TreeSet<>(allowedExtensions) + ".");
        }
        if (!isAcceptableContentType(audio.contentType())) {
            throw new AudioValidationException(Code.UNSUPPORTED_FORMAT,
                    "Content-Type não suportado: " + sanitize(audio.contentType()) + ".");
        }
        if (!AudioSignatures.matches(extension, audio.content())) {
            throw new AudioValidationException(Code.INVALID_CONTENT,
                    "O conteúdo do arquivo não corresponde ao formato ." + extension + " informado.");
        }
    }

    static String extensionOf(String filename) {
        if (filename == null) {
            return null;
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return null;
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT).strip();
    }

    private static boolean isAcceptableContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return true;
        }
        String base = contentType.split(";", 2)[0].strip().toLowerCase(Locale.ROOT);
        return base.startsWith("audio/")
                || base.equals("video/mp4")
                || base.equals("video/webm")
                || base.equals("video/ogg")
                || base.equals("application/ogg")
                || base.equals("application/octet-stream");
    }

    private static String sanitize(String value) {
        String cleaned = value.replaceAll("\\p{Cntrl}", "");
        return cleaned.length() > 60 ? cleaned.substring(0, 60) : cleaned;
    }
}
