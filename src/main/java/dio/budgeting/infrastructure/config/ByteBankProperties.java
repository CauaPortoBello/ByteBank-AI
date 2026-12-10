package dio.budgeting.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

/** Propriedades "bytebank.*" (veja application.yml). */
@ConfigurationProperties(prefix = "bytebank")
public record ByteBankProperties(
        @DefaultValue("America/Sao_Paulo") String timezone,
        @DefaultValue Ai ai,
        @DefaultValue Audio audio,
        @DefaultValue Assistant assistant,
        @DefaultValue RateLimit rateLimit,
        @DefaultValue Security security) {

    /** {@code mode}: "openai" (provedor real) ou "simulated" (serviços simulados). */
    public record Ai(@DefaultValue("openai") String mode) {
    }

    public record Audio(@DefaultValue("5MB") DataSize maxSize) {
    }

    public record Assistant(@DefaultValue("500") int maxMessageLength,
                            @DefaultValue("3") int maxWritesPerRequest) {
    }

    public record RateLimit(@DefaultValue("true") boolean enabled,
                            @DefaultValue("120") int requestsPerMinute,
                            @DefaultValue("20") int aiRequestsPerMinute) {
    }

    public record Security(@DefaultValue("") String apiKey) {
    }
}
