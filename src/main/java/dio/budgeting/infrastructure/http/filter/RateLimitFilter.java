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

/**
 * Limite de requisições por IP e por minuto. Endpoints do assistente (que consomem o provedor de IA,
 * com custo) têm um limite mais baixo. Usa {@code getRemoteAddr()}: atrás de proxy reverso configure
 * o servidor para respeitar X-Forwarded-For (server.forward-headers-strategy).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String AI_PREFIX = "/api/v1/assistant";

    private final ByteBankProperties.RateLimit config;
    private final ObjectMapper mapper;
    private final FixedWindowRateLimiter general = new FixedWindowRateLimiter(60_000, System::currentTimeMillis);
    private final FixedWindowRateLimiter ai = new FixedWindowRateLimiter(60_000, System::currentTimeMillis);

    public RateLimitFilter(ByteBankProperties properties, ObjectMapper mapper) {
        this.config = properties.rateLimit();
        this.mapper = mapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !config.enabled() || !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String client = request.getRemoteAddr();
        FixedWindowRateLimiter.Decision decision = general.tryAcquire(client, config.requestsPerMinute());
        if (decision.allowed() && request.getRequestURI().startsWith(AI_PREFIX)) {
            decision = ai.tryAcquire(client, config.aiRequestsPerMinute());
        }
        if (!decision.allowed()) {
            response.setHeader("Retry-After", String.valueOf(decision.retryAfterSeconds()));
            ApiErrorWriter.write(response, mapper, HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                    "Limite de requisições excedido. Tente novamente em " + decision.retryAfterSeconds() + "s.",
                    request.getRequestURI());
            return;
        }
        chain.doFilter(request, response);
    }
}
