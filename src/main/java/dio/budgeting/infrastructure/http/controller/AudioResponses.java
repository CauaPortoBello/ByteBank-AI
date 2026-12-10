package dio.budgeting.infrastructure.http.controller;

import dio.budgeting.application.port.AssistantResult;
import dio.budgeting.application.port.SpeechAudio;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Monta a resposta em áudio. Textos vão em cabeçalhos codificados (URL-encoded, truncados). */
final class AudioResponses {

    private static final int MAX_HEADER_CHARS = 300;

    private AudioResponses() {
    }

    static ResponseEntity<byte[]> of(AssistantResult result) {
        SpeechAudio speech = result.speech();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(speech.contentType()));
        headers.setContentDisposition(
                ContentDisposition.inline().filename("resposta." + speech.fileExtension()).build());
        headers.set("X-AI-Mode", result.mode().name());
        headers.set("X-Reply-Text", encode(result.reply()));
        if (result.transcript() != null) {
            headers.set("X-Transcript", encode(result.transcript()));
        }
        return new ResponseEntity<>(speech.content(), headers, HttpStatus.OK);
    }

    private static String encode(String value) {
        String cut = value.length() > MAX_HEADER_CHARS ? value.substring(0, MAX_HEADER_CHARS) : value;
        return URLEncoder.encode(cut, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
