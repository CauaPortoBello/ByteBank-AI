package dio.budgeting.infrastructure.http.filter;

import dio.budgeting.infrastructure.persistence.entity.AuditLogEntity;
import dio.budgeting.infrastructure.persistence.repository.AuditLogJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Registra a auditoria em log (logger "AUDIT") e na tabela audit_logs. Guarda somente
 * data/hora, método, caminho (SEM query string), status e duração. Falhas de auditoria nunca
 * derrubam a requisição.
 */
@Component
public class AuditRecorder {

    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");

    private final AuditLogJpaRepository repository;

    public AuditRecorder(AuditLogJpaRepository repository) {
        this.repository = repository;
    }

    public void record(Instant at, String method, String path, int status, long durationMs) {
        String safePath = sanitize(path);
        AUDIT.info("at={} method={} path={} status={} durationMs={}", at, method, safePath, status, durationMs);
        try {
            repository.save(new AuditLogEntity(at, method, safePath, status, durationMs));
        } catch (RuntimeException e) {
            AUDIT.warn("Não foi possível persistir o registro de auditoria ({})", e.getClass().getSimpleName());
        }
    }

    private static String sanitize(String value) {
        String clean = value == null ? "" : value.replaceAll("\\p{Cntrl}", "_");
        return clean.length() > 255 ? clean.substring(0, 255) : clean;
    }
}
