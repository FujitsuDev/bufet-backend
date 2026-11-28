package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.dto.order.CreateOrderDto;
import ru.fujitsu.cafeteria.dto.order.OrderClientDto;
import ru.fujitsu.cafeteria.dto.order.OrderSellerDto;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;

import java.util.List;

@Mapper(componentModel = "spring", uses = OrderItemMapper.class)
public interface OrderMapper {
    OrderClientDto toClientDto(Order entity);

    List<OrderClientDto> toClientDtos(List<Order> entities);

    OrderSellerDto toSellerDto(Order entity);

    List<OrderSellerDto> toSellerDtos(List<Order> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "expiresAt", ignore = true)
    @Mapping(target = "idempotencyKey", ignore = true)
    @Mapping(target = "cafeteriaId", source = "dto.cafeteriaId")
    @Mapping(target = "cafeteriaAddress", source = "dto.cafeteriaAddress")
    @Mapping(target = "clientId", source = "clientPrincipal.id")
    @Mapping(target = "clientName", source = "clientPrincipal.fullName")
    @Mapping(target = "pickupTime", ignore = true)
    @Mapping(target = "items", ignore = true)
    Order create(CreateOrderDto dto, UserPrincipal clientPrincipal);
}
