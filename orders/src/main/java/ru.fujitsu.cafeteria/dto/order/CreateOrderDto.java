package ru.fujitsu.cafeteria.dto.order;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import ru.fujitsu.cafeteria.dto.order.orderitem.CreateOrderItemDto;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateOrderDto {
    Long id;

    Long cafeteriaId;

    String cafeteriaAddress;

    List<CreateOrderItemDto> items = new ArrayList<>();
}
