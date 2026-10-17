package ru.fujitsu.cafeteria.dto.order;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import ru.fujitsu.cafeteria.dto.order.orderitem.OrderItemDto;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderClientDto {
    Long id;

    Long cafeteriaId;

    String cafeteriaAddress;

    LocalDateTime pickupTime;

    OrderStatus status;

    List<OrderItemDto> items;
}
