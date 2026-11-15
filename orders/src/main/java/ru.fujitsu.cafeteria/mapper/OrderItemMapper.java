package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.db.OrderItem;
import ru.fujitsu.cafeteria.dto.order.orderitem.CreateOrderItemDto;
import ru.fujitsu.cafeteria.dto.order.orderitem.OrderItemDto;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrderItemMapper {
    @Mapping(target = "orderId", source = "order.id")
    @Mapping(target = "productId", source = "productId")
    OrderItemDto toDto(OrderItem entity);

    List<OrderItemDto> toDtos(List<OrderItem> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "menuPositionId", ignore = true)
    @Mapping(target = "order", source = "order")
    @Mapping(target = "productId", source = "dto.productId")
    @Mapping(target = "productName", source = "dto.productName")
    @Mapping(target = "pricePerUnit", ignore = true)
    @Mapping(target = "count", source = "dto.count")
    OrderItem create(CreateOrderItemDto dto, Order order);

    @Mapping(target = "order", ignore = true)
    @Mapping(target = "menuPositionId", ignore = true)
    @Mapping(target = "pricePerUnit", ignore = true)
    OrderItem toEntity(OrderItemDto dto);

    List<OrderItem> toEntities(List<OrderItemDto> items);
}
