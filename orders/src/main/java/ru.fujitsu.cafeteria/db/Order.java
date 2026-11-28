package ru.fujitsu.cafeteria.db;

import java.time.Duration;
import java.time.Instant;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.FieldNameConstants;
import org.springframework.http.HttpStatus;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;
import ru.fujitsu.cafeteria.exception.InvalidOrderStatusUpdateException;
import ru.fujitsu.cafeteria.exception.OrderRequestException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "orders")
@FieldDefaults(level = AccessLevel.PRIVATE)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@FieldNameConstants
public class Order {

    @Id
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "order-id-gen"
    )
    @SequenceGenerator(
            name = "order-id-gen",
            sequenceName = "order_id_seq",
            allocationSize = 5
    )
    Long id;

    @Version
    Long version;

    @Column(nullable = false)
    Long cafeteriaId;

    @Column(nullable = false)
    String cafeteriaAddress;

    @Column(nullable = false)
    UUID clientId;

    @Column(updatable = false)
    String idempotencyKey;

    @Column(nullable = false)
    String clientName;

    @Column(nullable = false, updatable = false)
    Instant createdAt = Instant.now();

    @Column(nullable = false, updatable = false)
    Instant expiresAt = createdAt.plus(Duration.ofHours(2));

    LocalDateTime pickupTime;

    @Enumerated(EnumType.STRING)
    @Setter(AccessLevel.NONE)
    OrderStatus status = OrderStatus.NOT_PAID;

    @Setter(AccessLevel.NONE)
    BigDecimal totalPrice = BigDecimal.ZERO;

    @OneToMany(
            mappedBy = "order",
            orphanRemoval = true,
            cascade = CascadeType.ALL,
            fetch = FetchType.LAZY
    )
    List<OrderItem> items = new ArrayList<>();

    public void updateStatus(OrderStatus newStatus) {
        if (status == null || !OrderStatus.statusTransitMap.get(status).contains(newStatus)) {
            throw new InvalidOrderStatusUpdateException(
                    String.format("Невозможно изменить статус заказа с %s на %s",
                            status,
                            newStatus
                    )
            );
        }
        status = newStatus;
    }

    public void addItems(List<OrderItem> newItems) {
        requireEditableItems();
        validateItems(newItems);
        List<OrderItem> combined = new ArrayList<>(items);
        combined.addAll(newItems);
        validateItems(combined);
        newItems.forEach(this::addItem);
        recalculateTotalPrice();
    }

    public void updateItemList(List<OrderItem> newItems) {
        validateItemUpdate(newItems);
        Map<Long, OrderItem> updates = newItems.stream()
                .filter(item -> item.getId() != null)
                .collect(Collectors.toMap(OrderItem::getId, item -> item));

        items.removeIf(item -> !updates.containsKey(item.getId()));
        items.forEach(item -> item.setCount(updates.get(item.getId()).getCount()));
        newItems.stream().filter(item -> item.getId() == null).forEach(this::addItem);
        recalculateTotalPrice();
    }

    public void validateItemUpdate(List<OrderItem> newItems) {
        requireEditableItems();
        validateItems(newItems);
        Map<Long, Long> existingProducts = items.stream()
                .filter(item -> item.getId() != null)
                .collect(Collectors.toMap(OrderItem::getId, OrderItem::getProductId));
        for (OrderItem item : newItems) {
            Long itemId = item.getId();
            if (itemId != null && !item.getProductId().equals(existingProducts.get(itemId))) {
                throw new OrderRequestException(HttpStatus.BAD_REQUEST, "INVALID_ORDER_ITEM",
                        "ID позиции должен принадлежать заказу и соответствовать исходному продукту");
            }
        }
    }

    public static void validateItems(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            throw new OrderRequestException(HttpStatus.BAD_REQUEST, "INVALID_ORDER_ITEM", "Укажите список позиций заказа");
        }
        Set<Long> products = new HashSet<>();
        for (OrderItem item : items) {
            if (item == null || item.getProductId() == null || item.getCount() == null || item.getCount() <= 0) {
                throw new OrderRequestException(HttpStatus.BAD_REQUEST, "INVALID_ORDER_ITEM",
                        "У каждой позиции должны быть продукт и положительное количество");
            }
            if (!products.add(item.getProductId())) {
                throw new OrderRequestException(HttpStatus.BAD_REQUEST, "DUPLICATE_PRODUCT_IN_ORDER",
                        "Продукт указан в заказе дважды: " + item.getProductId());
            }
        }
    }

    private void requireEditableItems() {
        if (status != OrderStatus.NOT_PAID) {
            throw new OrderRequestException(HttpStatus.CONFLICT, "ORDER_ITEMS_LOCKED",
                    "Состав можно изменить только у неоплаченного заказа");
        }
    }

    private void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }

    private void recalculateTotalPrice() {
        totalPrice = items.stream()
                .map(OrderItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
