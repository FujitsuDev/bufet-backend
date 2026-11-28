package ru.fujitsu.cafeteria.db;

import org.springframework.http.HttpStatus;
import ru.fujitsu.cafeteria.exception.OrderRequestException;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.FieldNameConstants;

import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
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
            generator = "order-item-id-gen"
    )
    @SequenceGenerator(
            name = "order-item-id-gen",
            sequenceName = "order_item_id_seq",
            allocationSize = 10
    )
    Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    Order order;

    @Column(nullable = false)
    Long productId;

    Long menuPositionId;

    @Column(nullable = false)
    String productName;

    @Column(nullable = false)
    BigDecimal pricePerUnit;

    @Column(nullable = false)
    Integer count;

    @Column(nullable = false)
    @Setter(AccessLevel.NONE)
    BigDecimal totalPrice = BigDecimal.ZERO;

    public void setPricePerUnit(BigDecimal pricePerUnit) {
        if (pricePerUnit == null || pricePerUnit.signum() <= 0 || pricePerUnit.scale() > 2
                || pricePerUnit.compareTo(new BigDecimal("99999999999999999.99")) > 0) {
            throw new OrderRequestException(HttpStatus.CONFLICT,
                    "MENU_POSITION_NOT_ORDERABLE", "Invalid menu price");
        }
        this.pricePerUnit = pricePerUnit;
        if (canCalculateTotalPrice()) {
            calculateTotalPrice();
        }
    }

    public void setCount(Integer count) {
        this.count = count;
        if (canCalculateTotalPrice()) {
            calculateTotalPrice();
        }
    }

    private void calculateTotalPrice() {
        this.totalPrice = pricePerUnit.multiply(BigDecimal.valueOf(count));
    }

    private boolean canCalculateTotalPrice() {
        return pricePerUnit != null && count != null;
    }
}
