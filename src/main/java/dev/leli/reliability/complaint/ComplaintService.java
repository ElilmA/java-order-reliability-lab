package dev.leli.reliability.complaint;

import dev.leli.reliability.locking.LocalKeyLock;
import dev.leli.reliability.order.OrderRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

@Service
public class ComplaintService {
    private final ComplaintRepository complaints;
    private final OrderRepository orders;
    private final LocalKeyLock locks;
    private final TransactionTemplate transactions;

    public ComplaintService(
            ComplaintRepository complaints,
            OrderRepository orders,
            LocalKeyLock locks,
            TransactionTemplate transactions
    ) {
        this.complaints = complaints;
        this.orders = orders;
        this.locks = locks;
        this.transactions = transactions;
    }

    public ComplaintResult submit(SubmitComplaintCommand command) {
        validate(command);
        String key = "complaint:" + command.tenantId() + ":" + command.orderId() + ":" + command.type();
        try {
            return locks.withLock(key, Duration.ofSeconds(2), () -> Objects.requireNonNull(
                    transactions.execute(status -> {
                        var existing = complaints.findByTenantIdAndOrderIdAndType(
                                command.tenantId(), command.orderId(), command.type());
                        if (existing.isPresent()) return new ComplaintResult(existing.get().getId(), false);

                        orders.findByTenantIdAndId(command.tenantId(), command.orderId())
                                .orElseThrow(() -> new IllegalArgumentException("Order not found for tenant"));

                        var complaint = new ComplaintEntity(
                                UUID.randomUUID().toString(),
                                command.tenantId(),
                                command.orderId(),
                                command.type(),
                                command.description()
                        );
                        complaints.saveAndFlush(complaint);
                        return new ComplaintResult(complaint.getId(), true);
                    })
            ));
        } catch (DataIntegrityViolationException race) {
            return Objects.requireNonNull(transactions.execute(status -> complaints
                    .findByTenantIdAndOrderIdAndType(command.tenantId(), command.orderId(), command.type())
                    .map(existing -> new ComplaintResult(existing.getId(), false))
                    .orElseThrow(() -> race)));
        }
    }

    private static void validate(SubmitComplaintCommand command) {
        if (command == null) throw new IllegalArgumentException("command is required");
        if (command.tenantId() == null || command.tenantId().isBlank()) throw new IllegalArgumentException("tenantId is required");
        if (command.orderId() == null || command.orderId().isBlank()) throw new IllegalArgumentException("orderId is required");
        if (command.type() == null || command.type().isBlank()) throw new IllegalArgumentException("type is required");
        if (command.description() == null || command.description().isBlank()) throw new IllegalArgumentException("description is required");
    }
}

