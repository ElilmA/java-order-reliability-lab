package dev.leli.reliability.locking;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

@Component
public class LocalKeyLock {
    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    public <T> T withLock(String key, Duration waitBudget, Supplier<T> work) {
        ReentrantLock lock = locks.computeIfAbsent(key, ignored -> new ReentrantLock());
        boolean acquired = false;
        try {
            acquired = lock.tryLock(waitBudget.toMillis(), TimeUnit.MILLISECONDS);
            if (!acquired) throw new LockUnavailableException(key);
            return work.get();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new LockUnavailableException(key);
        } finally {
            if (acquired) lock.unlock();
            if (!lock.isLocked() && !lock.hasQueuedThreads()) locks.remove(key, lock);
        }
    }
}

