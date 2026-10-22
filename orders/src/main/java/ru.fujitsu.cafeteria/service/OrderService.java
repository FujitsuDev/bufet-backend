package ru.fujitsu.cafeteria.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ru.fujitsu.cafeteria.dto.order.UpdateOrderDto;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.dto.filter.OrderFilter;
import ru.fujitsu.cafeteria.dto.order.CreateOrderDto;

import java.util.UUID;

public interface OrderService {
    Page<Order> getWithPaginationByClient(Pageable pageable, OrderFilter filter, UUID clientId);

    Page<Order> getWithPaginationBySeller(Pageable pageable, OrderFilter filter, UUID sellerId);

    Page<Order> getWithPagination(Pageable pageable, OrderFilter filter, UUID clientId, Long sellerId);

    Order create(CreateOrderDto dto, UserPrincipal principal);

    void cancelByClient(Long id, UserPrincipal principal);

    void cancelById(Long id);

    Order findById(Long id);

    void handOver(Long id, UserPrincipal principal);

    void cancelBySeller(Long id, UserPrincipal principal);

    void update(Long id, UpdateOrderDto dto, UserPrincipal principal);

    void accept(Long id, UserPrincipal principal);

    void ready(Long id, UserPrincipal principal);
}
