package dio.budgeting.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/** Registro de auditoria de requisições. Guarda apenas metadados — nunca corpo, query string ou cabeçalhos. */
@Entity
@Table(name = "audit_logs", indexes = @Index(name = "idx_audit_logs_occurred_at", columnList = "occurred_at"))
public class AuditLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "http_method", nullable = false, length = 10)
    private String httpMethod;

    @Column(name = "path", nullable = false, length = 255)
    private String path;

    @Column(name = "status", nullable = false)
    private int status;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    protected AuditLogEntity() {
        // exigido pelo JPA
    }

    public AuditLogEntity(Instant occurredAt, String httpMethod, String path, int status, long durationMs) {
        this.occurredAt = occurredAt;
        this.httpMethod = httpMethod;
        this.path = path;
        this.status = status;
        this.durationMs = durationMs;
    }

    public Long getId() {
        return id;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public String getPath() {
        return path;
    }

    public int getStatus() {
        return status;
    }

    public long getDurationMs() {
        return durationMs;
    }
}
