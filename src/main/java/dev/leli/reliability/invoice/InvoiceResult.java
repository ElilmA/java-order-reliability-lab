package dev.leli.reliability.invoice;

public record InvoiceResult(String invoiceId, String orderId, boolean created) {}

