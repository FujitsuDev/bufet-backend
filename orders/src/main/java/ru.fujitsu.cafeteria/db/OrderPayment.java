package ru.fujitsu.cafeteria.db;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_payments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderPayment {

    public enum State {
        CHARGE_PENDING, CHARGED, REFUND_PENDING, REFUNDED
    }

    @Id
    private Long orderId;

    @Column(nullable = false, updatable = false)
    private UUID chargeKey;

    @Column(nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private State state;

    private String paymentReference;
    private UUID refundKey;

    public OrderPayment(Long orderId, BigDecimal amount) {
        this.orderId = orderId;
        this.amount = amount;
        chargeKey = UUID.randomUUID();
        state = State.CHARGE_PENDING;
    }

    public void confirmCharge(String reference) {
        paymentReference = reference;
        state = State.CHARGED;
    }

    public void prepareRefund() {
        refundKey = UUID.randomUUID();
        state = State.REFUND_PENDING;
    }

    public void rejectRefund() {
        refundKey = null;
        state = State.CHARGED;
    }

    public void confirmRefund() {
        state = State.REFUNDED;
    }
}
