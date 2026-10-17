package ru.fujitsu.cafeteria.exception;

public class InvalidOrderStatusUpdateException extends RuntimeException {
    public InvalidOrderStatusUpdateException(String message) {
        super(message);
    }
}
