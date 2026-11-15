package ru.fujitsu.cafeteria.db;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "stock_reservations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long orderId;

    @Column(nullable = false, updatable = false)
    private Long menuPositionId;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private State state;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    public StockReservation(Long orderId, Long menuPositionId, int quantity) {
        this.orderId = orderId;
        this.menuPositionId = menuPositionId;
        this.quantity = quantity;
        this.state = State.ACTIVE;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public void changeQuantity(int quantity) {
        this.quantity = quantity;
        this.updatedAt = Instant.now();
    }

    public void release() {
        this.state = State.RELEASED;
        this.updatedAt = Instant.now();
    }

    public void commit() {
        this.state = State.COMMITTED;
        this.updatedAt = Instant.now();
    }

    public enum State {
        ACTIVE, RELEASED, COMMITTED
    }
}
