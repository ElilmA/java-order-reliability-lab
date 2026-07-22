package dev.leli.reliability.order;

public record CancellationResult(String orderId, boolean changed, OrderStatus status) {}

