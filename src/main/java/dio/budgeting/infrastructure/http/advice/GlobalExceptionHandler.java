package dio.budgeting.infrastructure.http.advice;

import dio.budgeting.application.exception.AiProviderException;
import dio.budgeting.application.exception.AudioValidationException;
import dio.budgeting.application.exception.InvalidRequestException;
import dio.budgeting.application.exception.TranscriptionException;
import dio.budgeting.domain.exception.DomainValidationException;
import dio.budgeting.domain.exception.TransactionNotFoundException;
import dio.budgeting.infrastructure.http.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.List;

/** Tratamento global: respostas padronizadas e sem vazamento de detalhes internos. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(DomainValidationException.class)
    ResponseEntity<ApiError> domainValidation(DomainValidationException e, HttpServletRequest req) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ERROR",
                "A transação não passou na validação financeira.", req, e.violations());
    }

    @ExceptionHandler(TransactionNotFoundException.class)
    ResponseEntity<ApiError> notFound(TransactionNotFoundException e, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, "TRANSACTION_NOT_FOUND", e.getMessage(), req, List.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    ResponseEntity<ApiError> invalidRequest(InvalidRequestException e, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", e.getMessage(), req, List.of());
    }

    @ExceptionHandler(AudioValidationException.class)
    ResponseEntity<ApiError> audioValidation(AudioValidationException e, HttpServletRequest req) {
        HttpStatus status = switch (e.code()) {
            case EMPTY_FILE -> HttpStatus.BAD_REQUEST;
            case FILE_TOO_LARGE -> HttpStatus.PAYLOAD_TOO_LARGE;
            case UNSUPPORTED_FORMAT, INVALID_CONTENT -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
        };
        return error(status, "AUDIO_" + e.code().name(), e.getMessage(), req, List.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ApiError> uploadTooLarge(MaxUploadSizeExceededException e, HttpServletRequest req) {
        return error(HttpStatus.PAYLOAD_TOO_LARGE, "AUDIO_FILE_TOO_LARGE",
                "O arquivo enviado excede o tamanho máximo permitido.", req, List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> beanValidation(MethodArgumentNotValidException e, HttpServletRequest req) {
        List<String> details = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .sorted()
                .toList();
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Requisição inválida.", req, details);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiError> constraintViolation(ConstraintViolationException e, HttpServletRequest req) {
        List<String> details = e.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .sorted()
                .toList();
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Parâmetros inválidos.", req, details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException e, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Corpo da requisição inválido ou malformado.",
                req, List.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> typeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Parâmetro inválido: '" + e.getName() + "'.",
                req, List.of());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<ApiError> missingParam(MissingServletRequestParameterException e, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST",
                "Parâmetro obrigatório ausente: '" + e.getParameterName() + "'.", req, List.of());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ResponseEntity<ApiError> missingPart(MissingServletRequestPartException e, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST",
                "Parte obrigatória ausente no multipart: '" + e.getRequestPartName() + "'.", req, List.of());
    }

    @ExceptionHandler(MultipartException.class)
    ResponseEntity<ApiError> multipart(MultipartException e, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST",
                "A requisição deve ser multipart/form-data com o arquivo no campo 'file'.", req, List.of());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiError> mediaType(HttpMediaTypeNotSupportedException e, HttpServletRequest req) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                "Content-Type não suportado para este endpoint.", req, List.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiError> methodNotAllowed(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", "Método HTTP não suportado.", req,
                List.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> noResource(NoResourceFoundException e, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "Recurso não encontrado.", req, List.of());
    }

    @ExceptionHandler(TranscriptionException.class)
    ResponseEntity<ApiError> transcription(TranscriptionException e, HttpServletRequest req) {
        log.warn("Falha de transcrição: {}", rootName(e));
        return error(HttpStatus.BAD_GATEWAY, "TRANSCRIPTION_ERROR", e.getMessage(), req, List.of());
    }

    @ExceptionHandler(AiProviderException.class)
    ResponseEntity<ApiError> aiProvider(AiProviderException e, HttpServletRequest req) {
        log.warn("Falha no provedor de IA: {}", rootName(e));
        return error(HttpStatus.BAD_GATEWAY, "AI_PROVIDER_ERROR", e.getMessage(), req, List.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> unexpected(Exception e, HttpServletRequest req) {
        log.error("Erro inesperado em {} {}", req.getMethod(), req.getRequestURI(), e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Erro interno inesperado.", req, List.of());
    }

    private static String rootName(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getClass().getSimpleName();
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String code, String message,
                                                  HttpServletRequest req, List<String> details) {
        ApiError body = new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), code, message,
                req.getRequestURI(), details);
        return ResponseEntity.status(status).body(body);
    }
}
