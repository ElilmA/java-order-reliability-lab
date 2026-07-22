package dev.leli.reliability;

import dev.leli.reliability.complaint.ComplaintRepository;
import dev.leli.reliability.complaint.ComplaintResult;
import dev.leli.reliability.complaint.ComplaintService;
import dev.leli.reliability.complaint.SubmitComplaintCommand;
import dev.leli.reliability.invoice.InvoiceFaultInjector;
import dev.leli.reliability.invoice.InvoiceRepository;
import dev.leli.reliability.invoice.InvoiceService;
import dev.leli.reliability.order.CancellationResult;
import dev.leli.reliability.order.CreateOrderCommand;
import dev.leli.reliability.order.InvoiceStatus;
import dev.leli.reliability.order.OrderRepository;
import dev.leli.reliability.order.OrderResult;
import dev.leli.reliability.order.OrderService;
import dev.leli.reliability.order.OrderStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class OrderReliabilityIntegrationTest {

    @Autowired OrderService orderService;
    @Autowired ComplaintService complaintService;
    @Autowired InvoiceService invoiceService;
    @Autowired InvoiceFaultInjector invoiceFaultInjector;
    @Autowired OrderRepository orderRepository;
    @Autowired ComplaintRepository complaintRepository;
    @Autowired InvoiceRepository invoiceRepository;

    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        invoiceRepository.deleteAll();
        complaintRepository.deleteAll();
        orderRepository.deleteAll();
        invoiceFaultInjector.reset();
        executor = Executors.newFixedThreadPool(32);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    void orderCreationIsIdempotent() {
        var command = command("checkout-001");

        OrderResult first = orderService.createOrder(command);
        OrderResult second = orderService.createOrder(command);

        assertThat(first.orderId()).isEqualTo(second.orderId());
        assertThat(first.created()).isTrue();
        assertThat(second.created()).isFalse();
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    void concurrentOrderCreationProducesOneOrder() throws Exception {
        var command = command("checkout-concurrent");
        List<OrderResult> results = runConcurrently(24, () -> orderService.createOrder(command));

        assertThat(results.stream().map(OrderResult::orderId).collect(java.util.stream.Collectors.toSet()))
                .hasSize(1);
        assertThat(results.stream().filter(OrderResult::created)).hasSize(1);
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    void timeoutCancellationChangesStateOnce() throws Exception {
        String orderId = orderService.createOrder(command("timeout-001")).orderId();
        List<CancellationResult> results = runConcurrently(16, () -> orderService.cancelTimedOutOrder(orderId));

        assertThat(results.stream().filter(CancellationResult::changed)).hasSize(1);
        assertThat(orderRepository.findById(orderId).orElseThrow().getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void duplicateComplaintsCollapseToOneRecord() throws Exception {
        String orderId = orderService.createOrder(command("complaint-001")).orderId();
        var command = new SubmitComplaintCommand("tenant-a", orderId, "DELIVERY_DELAY", "Synthetic delayed delivery");
        List<ComplaintResult> results = runConcurrently(20, () -> complaintService.submit(command));

        Set<String> ids = results.stream().map(ComplaintResult::complaintId).collect(java.util.stream.Collectors.toSet());
        assertThat(ids).hasSize(1);
        assertThat(results.stream().filter(ComplaintResult::created)).hasSize(1);
        assertThat(complaintRepository.count()).isEqualTo(1);
    }

    @Test
    void invoiceAndOrderStateCommitTogether() {
        String orderId = orderService.createOrder(command("invoice-001")).orderId();

        invoiceService.issueInvoice("tenant-a", orderId, "SYNTHETIC-TAX-ID");

        assertThat(invoiceRepository.findByOrderId(orderId)).isPresent();
        assertThat(orderRepository.findById(orderId).orElseThrow().getInvoiceStatus()).isEqualTo(InvoiceStatus.ISSUED);
    }

    @Test
    void invoiceFailureRollsBackBothWrites() {
        String orderId = orderService.createOrder(command("invoice-failure")).orderId();
        invoiceFaultInjector.failNext();

        assertThatThrownBy(() -> invoiceService.issueInvoice("tenant-a", orderId, "SYNTHETIC-TAX-ID"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("synthetic invoice failure");

        assertThat(invoiceRepository.findByOrderId(orderId)).isEmpty();
        assertThat(orderRepository.findById(orderId).orElseThrow().getInvoiceStatus()).isEqualTo(InvoiceStatus.PENDING);
    }

    private CreateOrderCommand command(String requestId) {
        return new CreateOrderCommand("tenant-a", "customer-1", requestId, new BigDecimal("199.00"));
    }

    private <T> List<T> runConcurrently(int count, Callable<T> task) throws Exception {
        CountDownLatch ready = new CountDownLatch(count);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                return task.call();
            }));
        }
        ready.await();
        start.countDown();

        List<T> results = new ArrayList<>();
        for (Future<T> future : futures) results.add(future.get());
        return results;
    }
}
