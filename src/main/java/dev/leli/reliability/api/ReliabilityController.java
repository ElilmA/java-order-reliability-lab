package dev.leli.reliability.api;

import dev.leli.reliability.complaint.ComplaintResult;
import dev.leli.reliability.complaint.ComplaintService;
import dev.leli.reliability.complaint.SubmitComplaintCommand;
import dev.leli.reliability.invoice.InvoiceResult;
import dev.leli.reliability.invoice.InvoiceService;
import dev.leli.reliability.order.CancellationResult;
import dev.leli.reliability.order.CreateOrderCommand;
import dev.leli.reliability.order.OrderResult;
import dev.leli.reliability.order.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api")
public class ReliabilityController {
    private final OrderService orders;
    private final ComplaintService complaints;
    private final InvoiceService invoices;

    public ReliabilityController(OrderService orders, ComplaintService complaints, InvoiceService invoices) {
        this.orders = orders;
        this.complaints = complaints;
        this.invoices = invoices;
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResult createOrder(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestBody CreateOrderRequest request
    ) {
        return orders.createOrder(new CreateOrderCommand(
                tenantId,
                request.customerId(),
                request.clientRequestId(),
                request.amount()
        ));
    }

    @PostMapping("/orders/{orderId}/timeout-cancel")
    public CancellationResult cancelTimedOutOrder(@PathVariable String orderId) {
        return orders.cancelTimedOutOrder(orderId);
    }

    @PostMapping("/orders/{orderId}/complaints")
    @ResponseStatus(HttpStatus.CREATED)
    public ComplaintResult submitComplaint(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @PathVariable String orderId,
            @RequestBody ComplaintRequest request
    ) {
        return complaints.submit(new SubmitComplaintCommand(tenantId, orderId, request.type(), request.description()));
    }

    @PostMapping("/orders/{orderId}/invoice")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceResult issueInvoice(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @PathVariable String orderId,
            @RequestBody InvoiceRequest request
    ) {
        return invoices.issueInvoice(tenantId, orderId, request.taxIdentity());
    }

    public record CreateOrderRequest(String customerId, String clientRequestId, BigDecimal amount) {}
    public record ComplaintRequest(String type, String description) {}
    public record InvoiceRequest(String taxIdentity) {}
}

