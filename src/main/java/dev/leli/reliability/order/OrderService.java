package dev.leli.reliability.order;

import dev.leli.reliability.locking.LocalKeyLock;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

@Service
public class OrderService {
    private static final Duration LOCK_WAIT = Duration.ofSeconds(2);

    private final OrderRepository orders;
    private final LocalKeyLock locks;
    private final TransactionTemplate transactions;

    public OrderService(OrderRepository orders, LocalKeyLock locks, TransactionTemplate transactions) {
        this.orders = orders;
        this.locks = locks;
        this.transactions = transactions;
    }

    public OrderResult createOrder(CreateOrderCommand command) {
        validate(command);
        String key = "order:create:" + command.tenantId() + ":" + command.customerId() + ":" + command.clientRequestId();
        try {
            return locks.withLock(key, LOCK_WAIT, () -> Objects.requireNonNull(transactions.execute(status -> {
                var existing = orders.findByTenantIdAndCustomerIdAndClientRequestId(
                        command.tenantId(), command.customerId(), command.clientRequestId());
                if (existing.isPresent()) return result(existing.get(), false);

                var order = new OrderEntity(
                        UUID.randomUUID().toString(),
                        command.tenantId(),
                        command.customerId(),
                        command.clientRequestId(),
                        command.amount()
                );
                orders.saveAndFlush(order);
                return result(order, true);
            })));
        } catch (DataIntegrityViolationException race) {
            return Objects.requireNonNull(transactions.execute(status -> orders
                    .findByTenantIdAndCustomerIdAndClientRequestId(
                            command.tenantId(), command.customerId(), command.clientRequestId())
                    .map(order -> result(order, false))
                    .orElseThrow(() -> race)));
        }
    }

    public CancellationResult cancelTimedOutOrder(String orderId) {
        if (orderId == null || orderId.isBlank()) throw new IllegalArgumentException("orderId is required");
        return locks.withLock("order:timeout:" + orderId, LOCK_WAIT, () -> Objects.requireNonNull(
                transactions.execute(status -> {
                    OrderEntity order = orders.findById(orderId)
                            .orElseThrow(() -> new IllegalArgumentException("Order not found"));
                    boolean changed = order.cancelIfCreated();
                    if (changed) orders.save(order);
                    return new CancellationResult(order.getId(), changed, order.getStatus());
                })
        ));
    }

    private static void validate(CreateOrderCommand command) {
        if (command == null) throw new IllegalArgumentException("command is required");
        if (command.tenantId() == null || command.tenantId().isBlank()) throw new IllegalArgumentException("tenantId is required");
        if (command.customerId() == null || command.customerId().isBlank()) throw new IllegalArgumentException("customerId is required");
        if (command.clientRequestId() == null || command.clientRequestId().isBlank()) throw new IllegalArgumentException("clientRequestId is required");
        if (command.amount() == null || command.amount().signum() <= 0) throw new IllegalArgumentException("amount must be positive");
    }

    private static OrderResult result(OrderEntity order, boolean created) {
        return new OrderResult(order.getId(), created, order.getStatus());
    }
}

