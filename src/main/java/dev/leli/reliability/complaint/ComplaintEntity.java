package dev.leli.reliability.complaint;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "complaints", uniqueConstraints = @UniqueConstraint(
        name = "uq_complaint_deduplication",
        columnNames = {"tenant_id", "order_id", "complaint_type"}
))
public class ComplaintEntity {
    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "tenant_id", length = 64, nullable = false)
    private String tenantId;

    @Column(name = "order_id", length = 36, nullable = false)
    private String orderId;

    @Column(name = "complaint_type", length = 64, nullable = false)
    private String type;

    @Column(length = 1000, nullable = false)
    private String description;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ComplaintEntity() {}

    public ComplaintEntity(String id, String tenantId, String orderId, String type, String description) {
        this.id = id;
        this.tenantId = tenantId;
        this.orderId = orderId;
        this.type = type;
        this.description = description;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
}

