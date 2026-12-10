package dio.budgeting.application.port;

/**
 * Áudio recebido pela API.
 *
 * @param transcriptHint usado SOMENTE no modo simulado: texto que o áudio representaria.
 *                       Ignorado pelo provedor real.
 */
public record AudioInput(String filename, String contentType, byte[] content, String transcriptHint) {
}
