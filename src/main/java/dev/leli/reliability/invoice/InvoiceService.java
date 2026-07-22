package dev.leli.reliability.invoice;

import dev.leli.reliability.locking.LocalKeyLock;
import dev.leli.reliability.order.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

@Service
public class InvoiceService {
    private final InvoiceRepository invoices;
    private final OrderRepository orders;
    private final LocalKeyLock locks;
    private final TransactionTemplate transactions;
    private final InvoiceFaultInjector faultInjector;

    public InvoiceService(
            InvoiceRepository invoices,
            OrderRepository orders,
            LocalKeyLock locks,
            TransactionTemplate transactions,
            InvoiceFaultInjector faultInjector
    ) {
        this.invoices = invoices;
        this.orders = orders;
        this.locks = locks;
        this.transactions = transactions;
        this.faultInjector = faultInjector;
    }

    public InvoiceResult issueInvoice(String tenantId, String orderId, String taxIdentity) {
        if (tenantId == null || tenantId.isBlank()) throw new IllegalArgumentException("tenantId is required");
        if (orderId == null || orderId.isBlank()) throw new IllegalArgumentException("orderId is required");
        if (taxIdentity == null || taxIdentity.isBlank()) throw new IllegalArgumentException("taxIdentity is required");

        return locks.withLock("invoice:" + orderId, Duration.ofSeconds(2), () -> Objects.requireNonNull(
                transactions.execute(status -> {
                    var existing = invoices.findByOrderId(orderId);
                    if (existing.isPresent()) {
                        return new InvoiceResult(existing.get().getId(), orderId, false);
                    }

                    var order = orders.findByTenantIdAndId(tenantId, orderId)
                            .orElseThrow(() -> new IllegalArgumentException("Order not found for tenant"));
                    order.markInvoiceIssued();

                    var invoice = new InvoiceEntity(UUID.randomUUID().toString(), tenantId, orderId, taxIdentity);
                    invoices.saveAndFlush(invoice);
                    orders.saveAndFlush(order);
                    faultInjector.afterPersistencePoint();
                    return new InvoiceResult(invoice.getId(), orderId, true);
                })
        ));
    }
}

