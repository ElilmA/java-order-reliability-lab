package dev.leli.reliability.invoice;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "invoices", uniqueConstraints = @UniqueConstraint(
        name = "uq_invoice_order",
        columnNames = {"order_id"}
))
public class InvoiceEntity {
    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "tenant_id", length = 64, nullable = false)
    private String tenantId;

    @Column(name = "order_id", length = 36, nullable = false)
    private String orderId;

    @Column(name = "tax_identity", length = 128, nullable = false)
    private String taxIdentity;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    protected InvoiceEntity() {}

    public InvoiceEntity(String id, String tenantId, String orderId, String taxIdentity) {
        this.id = id;
        this.tenantId = tenantId;
        this.orderId = orderId;
        this.taxIdentity = taxIdentity;
        this.issuedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getOrderId() { return orderId; }
}

