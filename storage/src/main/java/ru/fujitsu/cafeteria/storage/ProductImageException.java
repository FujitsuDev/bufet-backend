package ru.fujitsu.cafeteria.storage;

public class ProductImageException extends RuntimeException {
    public enum Reason {
        INVALID_IMAGE, IMAGE_TOO_LARGE, UNSUPPORTED_IMAGE_FORMAT, STORAGE_UNAVAILABLE
    }

    private final Reason reason;

    ProductImageException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
