package dev.leli.reliability.order;

import java.math.BigDecimal;

public record CreateOrderCommand(
        String tenantId,
        String customerId,
        String clientRequestId,
        BigDecimal amount
) {}

