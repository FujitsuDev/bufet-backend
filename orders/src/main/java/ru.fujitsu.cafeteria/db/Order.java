package ru.fujitsu.cafeteria.db;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.FieldNameConstants;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;
import ru.fujitsu.cafeteria.exception.InvalidOrderStatusUpdateException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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

    @Column(nullable = false)
    Long cafeteriaId;

    @Column(nullable = false)
    String cafeteriaAddress;

    @Column(nullable = false)
    UUID clientId;

    @Column(nullable = false)
    String clientName;

    LocalDateTime pickupTime;

    @Enumerated(EnumType.STRING)
    OrderStatus status;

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
        if(!OrderStatus.statusTransitMap.get(status).contains(newStatus)) {
            throw new InvalidOrderStatusUpdateException(
                    String.format("Невозможно изменить статус заказа с %s на %s",
                            status,
                            OrderStatus.CANCELLED
                    )
            );
        }
        status = newStatus;
    }

    public void addItems(List<OrderItem> newItems) {
        if (newItems != null) {
            newItems.forEach(this::addItem);
        }
        recalculateTotalPrice();
    }

    public void updateItemList(List<OrderItem> newItems) {
        if (newItems != null) {
            Map<Long, OrderItem> newItemMap = newItems.stream()
                    .filter(it -> it.getId() != null)
                    .collect(Collectors.toMap(OrderItem::getId, oi -> oi));

            items.removeIf(it -> it.getId() != null && !newItemMap.containsKey(it.getId()));

            for (OrderItem newItem : newItems) {
                if (newItem.getId() == null) {
                    addItem(newItem);
                } else {
                    items.stream()
                            .filter(it -> it.getId().equals(newItem.getId()))
                            .findFirst()
                            .ifPresent(cur -> {
                                cur.setCount(newItem.getCount());
                                cur.setPricePerUnit(newItem.getPricePerUnit());
                            });
                }
            }

            recalculateTotalPrice();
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
