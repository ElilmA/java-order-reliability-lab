package dev.leli.reliability.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "orders", uniqueConstraints = @UniqueConstraint(
        name = "uq_order_idempotency",
        columnNames = {"tenant_id", "customer_id", "client_request_id"}
))
public class OrderEntity {
    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "tenant_id", length = 64, nullable = false)
    private String tenantId;

    @Column(name = "customer_id", length = 64, nullable = false)
    private String customerId;

    @Column(name = "client_request_id", length = 128, nullable = false)
    private String clientRequestId;

    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(length = 32, nullable = false)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "invoice_status", length = 32, nullable = false)
    private InvoiceStatus invoiceStatus;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Version
    private long version;

    protected OrderEntity() {}

    public OrderEntity(String id, String tenantId, String customerId, String clientRequestId, BigDecimal amount) {
        this.id = id;
        this.tenantId = tenantId;
        this.customerId = customerId;
        this.clientRequestId = clientRequestId;
        this.amount = amount;
        this.status = OrderStatus.CREATED;
        this.invoiceStatus = InvoiceStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public boolean cancelIfCreated() {
        if (status != OrderStatus.CREATED) return false;
        status = OrderStatus.CANCELLED;
        return true;
    }

    public void markInvoiceIssued() {
        if (status == OrderStatus.CANCELLED) throw new IllegalStateException("Cancelled orders cannot be invoiced");
        invoiceStatus = InvoiceStatus.ISSUED;
    }

    public String getId() { return id; }
    public String getTenantId() { return tenantId; }
    public String getCustomerId() { return customerId; }
    public String getClientRequestId() { return clientRequestId; }
    public BigDecimal getAmount() { return amount; }
    public OrderStatus getStatus() { return status; }
    public InvoiceStatus getInvoiceStatus() { return invoiceStatus; }
    public Instant getCreatedAt() { return createdAt; }
}

