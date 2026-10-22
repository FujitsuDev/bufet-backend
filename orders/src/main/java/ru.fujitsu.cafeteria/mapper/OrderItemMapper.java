package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Context;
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
    @Mapping(target = "order", source = "order")
    @Mapping(target = "productId", source = "dto.productId")
    @Mapping(target = "productName", source = "dto.productName")
    @Mapping(target = "pricePerUnit", source = "dto.pricePerUnit")
    @Mapping(target = "count", source = "dto.count")
    OrderItem create(CreateOrderItemDto dto, Order order);

    List<OrderItem> create(List<CreateOrderItemDto> dtos, @Context Order order);

    @Mapping(target = "order", ignore = true)
    OrderItem toEntity(OrderItemDto dto);

    List<OrderItem> toEntities(List<OrderItemDto> items);
}
