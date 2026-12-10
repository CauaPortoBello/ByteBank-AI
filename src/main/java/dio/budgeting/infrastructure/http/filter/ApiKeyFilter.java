package dio.budgeting.infrastructure.http.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import dio.budgeting.infrastructure.config.ByteBankProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Se BYTEBANK_API_KEY estiver definida, exige o cabeçalho X-API-Key em /api/** (comparação em tempo constante). */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 30)
public class ApiKeyFilter extends OncePerRequestFilter {

    private final byte[] expected;
    private final ObjectMapper mapper;

    public ApiKeyFilter(ByteBankProperties properties, ObjectMapper mapper) {
        String key = properties.security().apiKey();
        this.expected = key == null || key.isBlank() ? null : key.getBytes(StandardCharsets.UTF_8);
        this.mapper = mapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return expected == null || !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String provided = request.getHeader("X-API-Key");
        boolean valid = provided != null
                && MessageDigest.isEqual(provided.getBytes(StandardCharsets.UTF_8), expected);
        if (!valid) {
            ApiErrorWriter.write(response, mapper, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                    "Chave de API ausente ou inválida (cabeçalho X-API-Key).", request.getRequestURI());
            return;
        }
        chain.doFilter(request, response);
    }
}
