package dev.leli.reliability.invoice;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class InvoiceFaultInjector {
    private final AtomicBoolean failNext = new AtomicBoolean();

    public void failNext() {
        failNext.set(true);
    }

    public void reset() {
        failNext.set(false);
    }

    public void afterPersistencePoint() {
        if (failNext.compareAndSet(true, false)) {
            throw new IllegalStateException("synthetic invoice failure after persistence point");
        }
    }
}

