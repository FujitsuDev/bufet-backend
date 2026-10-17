package ru.fujitsu.cafeteria.dto.order.orderitem;


import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderItemDto {
    Long id;

    Long orderId;

    Long productId;

    String productName;

    BigDecimal pricePerUnit;

    Integer count;

    BigDecimal totalPrice;
}
