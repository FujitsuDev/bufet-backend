package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.db.OrderItem;
import ru.fujitsu.cafeteria.dto.orderitem.CreateOrderItemDto;
import ru.fujitsu.cafeteria.dto.orderitem.OrderItemDto;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrderItemMapper {
    @Mapping(target = "orderId", source = "order.id")
    OrderItemDto toDto(OrderItem entity);

    List<OrderItemDto> toDtos(List<OrderItem> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "order", source = "order")
    @Mapping(target = "productId", source = "dto.productId")
    @Mapping(target = "productName", source = "dto.productName")
    @Mapping(target = "pricePerUnit", source = "dto.pricePerUnit")
    @Mapping(target = "count", source = "dto.count")
    OrderItem create(CreateOrderItemDto dto, Order order);

    default List<OrderItem> create(List<CreateOrderItemDto> dtos, Order order) {
        return dtos.stream().map(dto -> create(dto, order)).toList();
    }
}
