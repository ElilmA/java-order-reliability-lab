package dev.leli.reliability.locking;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalKeyLockTest {

    @Test
    void rejectsASecondOwnerAfterTheWaitBudget() throws Exception {
        var lock = new LocalKeyLock();
        var held = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var executor = Executors.newSingleThreadExecutor();

        var owner = executor.submit(() -> lock.withLock("order:1", Duration.ofSeconds(1), () -> {
            held.countDown();
            try {
                release.await();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            return null;
        }));

        held.await();
        assertThatThrownBy(() -> lock.withLock("order:1", Duration.ofMillis(20), () -> null))
                .isInstanceOf(LockUnavailableException.class);

        release.countDown();
        owner.get();
        executor.shutdownNow();
    }
}

