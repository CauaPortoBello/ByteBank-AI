package dio.budgeting.application.service;

/** Verificação leve de "assinatura" (magic bytes) para barrar arquivos que só fingem ser áudio. */
final class AudioSignatures {

    private AudioSignatures() {
    }

    static boolean matches(String extension, byte[] b) {
        return switch (extension) {
            case "wav" -> b.length >= 12 && ascii(b, 0, "RIFF") && ascii(b, 8, "WAVE");
            case "mp3", "mpeg", "mpga" -> ascii(b, 0, "ID3")
                    || (b.length >= 2 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xE0) == 0xE0);
            case "ogg" -> ascii(b, 0, "OggS");
            case "flac" -> ascii(b, 0, "fLaC");
            case "webm" -> b.length >= 4 && (b[0] & 0xFF) == 0x1A && (b[1] & 0xFF) == 0x45
                    && (b[2] & 0xFF) == 0xDF && (b[3] & 0xFF) == 0xA3;
            case "mp4", "m4a" -> b.length >= 12 && ascii(b, 4, "ftyp");
            default -> true;
        };
    }

    private static boolean ascii(byte[] data, int offset, String expected) {
        if (data.length < offset + expected.length()) {
            return false;
        }
        for (int i = 0; i < expected.length(); i++) {
            if (data[offset + i] != (byte) expected.charAt(i)) {
                return false;
            }
        }
        return true;
    }
}
