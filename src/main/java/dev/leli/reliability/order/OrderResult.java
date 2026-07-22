package dev.leli.reliability.order;

public record OrderResult(String orderId, boolean created, OrderStatus status) {}

