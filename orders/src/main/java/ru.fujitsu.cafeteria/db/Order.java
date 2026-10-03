package ru.fujitsu.cafeteria.db;

import lombok.experimental.FieldNameConstants;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
            sequenceName = "order-id-seq",
            allocationSize = 5
    )
    Long id;

    @Column(nullable = false)
    Long cafeteriaId;

    @Column(nullable = false)
    String cafeteriaAddress;

    @Column(nullable = false)
    Long clientId;

    @Column(nullable = false)
    String clientName;

    LocalDateTime pickupTime;

    @Enumerated(EnumType.STRING)
    OrderStatus status;

    @OneToMany(
            mappedBy = "order",
            orphanRemoval = true,
            cascade = CascadeType.ALL,
            fetch = FetchType.LAZY
    )
    List<OrderItem> items = new ArrayList<>();
}
