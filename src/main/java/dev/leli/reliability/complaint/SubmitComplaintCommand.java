package dev.leli.reliability.complaint;

public record SubmitComplaintCommand(
        String tenantId,
        String orderId,
        String type,
        String description
) {}

