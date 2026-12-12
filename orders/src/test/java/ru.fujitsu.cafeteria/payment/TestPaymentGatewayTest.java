package ru.fujitsu.cafeteria.payment;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class TestPaymentGatewayTest {

    @Test
    void onlyRegistersWithTestProfileAndAcceptsOperationRetries() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("test");
            context.register(TestPaymentGateway.class);
            context.refresh();

            var gateway = context.getBean(PaymentGateway.class);
            var amount = new BigDecimal("125.50");
            var chargeKey = UUID.randomUUID();
            var refundKey = UUID.randomUUID();
            String reference = gateway.charge(chargeKey, amount);

            assertThat(reference).isNotBlank().isEqualTo(gateway.charge(chargeKey, amount));
            assertThatCode(() -> {
                gateway.refund(refundKey, reference);
                gateway.refund(refundKey, reference);
            }).doesNotThrowAnyException();
        }
    }

    @Test
    void doesNotRegisterInDefaultProfile() {
        try (var context = new AnnotationConfigApplicationContext(TestPaymentGateway.class)) {
            assertThat(context.getBeansOfType(PaymentGateway.class)).isEmpty();
        }
    }
}
