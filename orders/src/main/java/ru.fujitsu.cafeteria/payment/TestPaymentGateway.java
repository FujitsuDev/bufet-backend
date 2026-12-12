package ru.fujitsu.cafeteria.payment;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@Profile("test")
class TestPaymentGateway implements PaymentGateway {

    @Override
    public String charge(UUID operationKey, BigDecimal amount) {
        return "test-" + operationKey;
    }

    @Override
    public void refund(UUID operationKey, String paymentReference) {
        // The test provider has no balance to update. The caller persists the outcome.
    }
}
