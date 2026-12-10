package dio.budgeting.application;

import dio.budgeting.application.exception.AudioValidationException;
import dio.budgeting.application.exception.AudioValidationException.Code;
import dio.budgeting.application.port.AudioInput;
import dio.budgeting.application.service.AudioValidator;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.fail;

class AudioValidatorTest {

    private final AudioValidator validator = new AudioValidator(1024, AudioValidator.DEFAULT_EXTENSIONS);

    private static byte[] wav() {
        byte[] b = new byte[64];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, b, 0, 4);
        System.arraycopy("WAVE".getBytes(StandardCharsets.US_ASCII), 0, b, 8, 4);
        return b;
    }

    private static AudioInput input(String name, String type, byte[] content) {
        return new AudioInput(name, type, content, null);
    }

    private Code codeOf(AudioInput audio) {
        try {
            validator.validate(audio);
        } catch (AudioValidationException e) {
            return e.code();
        }
        return fail("Era esperada uma AudioValidationException");
    }

    @Test
    void acceptsValidWav() {
        assertThatCode(() -> validator.validate(input("voz.WAV", "audio/wav", wav()))).doesNotThrowAnyException();
    }

    @Test
    void acceptsBrowserRecordingsWithCodecParameter() {
        byte[] webm = {0x1A, 0x45, (byte) 0xDF, (byte) 0xA3, 1, 2, 3, 4};
        assertThatCode(() -> validator.validate(input("gravacao.webm", "audio/webm;codecs=opus", webm)))
                .doesNotThrowAnyException();
    }

    @Test
    void acceptsMp3WithId3TagAndWithFrameSync() {
        assertThatCode(() -> validator.validate(input("a.mp3", "audio/mpeg", "ID3....".getBytes(StandardCharsets.US_ASCII))))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.validate(input("b.mp3", null, new byte[] {(byte) 0xFF, (byte) 0xFB, 0, 0})))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsEmptyOrMissingFile() {
        assertThat(codeOf(input("a.wav", "audio/wav", new byte[0]))).isEqualTo(Code.EMPTY_FILE);
        assertThat(codeOf(input("a.wav", "audio/wav", null))).isEqualTo(Code.EMPTY_FILE);
        assertThat(codeOf(null)).isEqualTo(Code.EMPTY_FILE);
    }

    @Test
    void rejectsFilesAboveTheLimit() {
        assertThat(codeOf(input("a.wav", "audio/wav", new byte[2048]))).isEqualTo(Code.FILE_TOO_LARGE);
    }

    @Test
    void rejectsUnsupportedExtensionsAndContentTypes() {
        assertThat(codeOf(input("virus.exe", "application/octet-stream", wav()))).isEqualTo(Code.UNSUPPORTED_FORMAT);
        assertThat(codeOf(input("semextensao", "audio/wav", wav()))).isEqualTo(Code.UNSUPPORTED_FORMAT);
        assertThat(codeOf(input(null, "audio/wav", wav()))).isEqualTo(Code.UNSUPPORTED_FORMAT);
        assertThat(codeOf(input("a.wav", "application/pdf", wav()))).isEqualTo(Code.UNSUPPORTED_FORMAT);
        assertThat(codeOf(input("a.wav", "text/html", wav()))).isEqualTo(Code.UNSUPPORTED_FORMAT);
    }

    @Test
    void rejectsFilesWhoseContentDoesNotMatchTheirExtension() {
        byte[] text = "isto nao e um audio".getBytes(StandardCharsets.UTF_8);
        assertThat(codeOf(input("fake.wav", "audio/wav", text))).isEqualTo(Code.INVALID_CONTENT);
        assertThat(codeOf(input("fake.mp3", "audio/mpeg", text))).isEqualTo(Code.INVALID_CONTENT);
        assertThat(codeOf(input("fake.ogg", "audio/ogg", text))).isEqualTo(Code.INVALID_CONTENT);
        assertThat(codeOf(input("fake.webm", "audio/webm", text))).isEqualTo(Code.INVALID_CONTENT);
    }
}
