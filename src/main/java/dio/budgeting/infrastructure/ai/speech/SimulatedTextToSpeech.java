package dio.budgeting.infrastructure.ai.speech;

import dio.budgeting.application.port.SpeechAudio;
import dio.budgeting.application.port.TextToSpeech;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * SÍNTESE DE VOZ SIMULADA: não gera fala. Devolve um WAV curto com dois bipes, apenas para
 * exercitar o fluxo de áudio sem provedor externo. NÃO é a voz da resposta.
 */
public class SimulatedTextToSpeech implements TextToSpeech {

    private static final int SAMPLE_RATE = 8000;

    @Override
    public SpeechAudio synthesize(String text) {
        byte[] pcm = pcm();
        ByteBuffer wav = ByteBuffer.allocate(44 + pcm.length).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        wav.putInt(36 + pcm.length);
        wav.put("WAVE".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        wav.put("fmt ".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        wav.putInt(16);
        wav.putShort((short) 1);
        wav.putShort((short) 1);
        wav.putInt(SAMPLE_RATE);
        wav.putInt(SAMPLE_RATE * 2);
        wav.putShort((short) 2);
        wav.putShort((short) 16);
        wav.put("data".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        wav.putInt(pcm.length);
        wav.put(pcm);
        return new SpeechAudio(wav.array(), "audio/wav", "wav");
    }

    private static byte[] pcm() {
        double[][] beeps = {{880, 0.15}, {0, 0.05}, {660, 0.15}};
        ByteBuffer out = ByteBuffer.allocate(SAMPLE_RATE * 2).order(ByteOrder.LITTLE_ENDIAN);
        int total = 0;
        for (double[] beep : beeps) {
            int samples = (int) (SAMPLE_RATE * beep[1]);
            for (int i = 0; i < samples; i++) {
                double envelope = Math.min(1.0, Math.min(i, samples - i) / 80.0);
                double value = beep[0] == 0 ? 0 : Math.sin(2 * Math.PI * beep[0] * i / SAMPLE_RATE) * 0.3 * envelope;
                out.putShort((short) (value * Short.MAX_VALUE));
                total += 2;
            }
        }
        byte[] result = new byte[total];
        System.arraycopy(out.array(), 0, result, 0, total);
        return result;
    }
}
