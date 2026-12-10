package dio.budgeting.infrastructure.http.dto;

import java.time.Instant;
import java.util.List;

/** Formato padronizado de erro de toda a API. */
public record ApiError(Instant timestamp, int status, String error, String code, String message,
                       String path, List<String> details) {
}
