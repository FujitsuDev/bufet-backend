package ru.fujitsu.cafeteria.exception;

import org.springframework.http.HttpStatus;

public class OrderExpiredException extends OrderRequestException {
    public OrderExpiredException() {
        super(HttpStatus.CONFLICT, "ORDER_EXPIRED", "Order payment deadline has expired");
    }
}
