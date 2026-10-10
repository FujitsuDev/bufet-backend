package ru.fujitsu.cafeteria.db;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.FieldNameConstants;

import java.math.BigDecimal;

@Entity
@Table(name = "order-items")
@FieldDefaults(level = AccessLevel.PRIVATE)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@FieldNameConstants
public class OrderItem {

    @Id
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "order-id-gen"
    )
    @SequenceGenerator(
            name = "order-id-gen",
            sequenceName = "order-id-seq",
            allocationSize = 10
    )
    Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    Order order;

    @Column(nullable = false)
    Long productId;

    @Column(nullable = false)
    String productName;

    Integer count;

    BigDecimal totalPrice;
}
