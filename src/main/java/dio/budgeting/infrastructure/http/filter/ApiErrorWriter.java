package dio.budgeting.infrastructure.http.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import dio.budgeting.infrastructure.http.dto.ApiError;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

/** Escreve o JSON de erro padrão a partir de filtros (que ficam fora do @RestControllerAdvice). */
final class ApiErrorWriter {

    private ApiErrorWriter() {
    }

    static void write(HttpServletResponse response, ObjectMapper mapper, HttpStatus status, String code,
                      String message, String path) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        mapper.writeValue(response.getOutputStream(),
                new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), code, message, path, List.of()));
    }
}
