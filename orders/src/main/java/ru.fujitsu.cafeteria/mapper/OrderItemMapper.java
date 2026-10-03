package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.fujitsu.cafeteria.db.OrderItem;
import ru.fujitsu.cafeteria.dto.orderitem.OrderItemDto;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrderItemMapper {
    @Mapping(target = "orderId", source = "order.id")
    @Mapping(target = "productId", source = "product.id")
    OrderItemDto toDto(OrderItemDto dto);

    List<OrderItemDto> toDtos(List<OrderItem> entities);
}
