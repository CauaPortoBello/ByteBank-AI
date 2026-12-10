package dio.budgeting.infrastructure.persistence.entity;

import dio.budgeting.domain.model.Category;
import dio.budgeting.domain.model.Transaction;
import dio.budgeting.domain.model.TransactionId;
import dio.budgeting.domain.model.TransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Entidade JPA. Fica isolada na infraestrutura: o domínio nunca a enxerga. */
@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_transactions_date", columnList = "transaction_date"),
        @Index(name = "idx_transactions_category_key", columnList = "category_key"),
        @Index(name = "idx_transactions_type", columnList = "transaction_type")
})
public class TransactionEntity implements Persistable<UUID> {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 10)
    private TransactionType type;

    @Column(name = "category_name", nullable = false, length = 60)
    private String categoryName;

    @Column(name = "category_key", nullable = false, length = 60)
    private String categoryKey;

    @Column(name = "transaction_date", nullable = false)
    private LocalDate date;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Transient
    private boolean newEntity = true;

    protected TransactionEntity() {
        // exigido pelo JPA
    }

    public static TransactionEntity fromDomain(Transaction t) {
        TransactionEntity e = new TransactionEntity();
        e.id = t.id().value();
        e.description = t.description();
        e.amount = t.amount();
        e.type = t.type();
        e.categoryName = t.category().name();
        e.categoryKey = t.category().key();
        e.date = t.date();
        e.createdAt = t.createdAt();
        return e;
    }

    public Transaction toDomain() {
        return new Transaction(new TransactionId(id), description, amount, type, new Category(categoryName),
                date, createdAt);
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.newEntity = false;
    }
}
