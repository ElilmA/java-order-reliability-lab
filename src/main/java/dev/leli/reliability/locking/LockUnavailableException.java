package dev.leli.reliability.locking;

public class LockUnavailableException extends RuntimeException {
    public LockUnavailableException(String key) {
        super("Lock wait budget exceeded for key: " + key);
    }
}

