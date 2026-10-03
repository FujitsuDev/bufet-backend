package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.dto.OrderClientDto;
import ru.fujitsu.cafeteria.dto.OrderSellerDto;

import java.util.List;

@Mapper(componentModel = "spring", uses = OrderItemMapper.class)
public interface OrderMapper {
    OrderClientDto toClientDto(Order entity);

    List<OrderClientDto> toClientDtos(List<Order> entities);

    OrderSellerDto toSellerDto(Order entity);

    List<OrderSellerDto> toSellerDtos(List<Order> entities);
}
