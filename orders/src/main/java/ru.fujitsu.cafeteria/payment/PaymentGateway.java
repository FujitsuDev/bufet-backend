package ru.fujitsu.cafeteria.payment;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentGateway {

    /**
     * Charges the amount and returns a non-blank payment reference of up to 255 characters.
     * Repeating an operation with the same key and arguments must return the original result.
     */
    String charge(UUID operationKey, BigDecimal amount);

    /**
     * Refunds the entire original payment. Repeating the operation with the same key and
     * reference must return the original result.
     */
    void refund(UUID operationKey, String paymentReference);
}
