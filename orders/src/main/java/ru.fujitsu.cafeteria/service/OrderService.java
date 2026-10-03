package ru.fujitsu.cafeteria.service;

import org.springframework.data.domain.Page;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.dto.filter.OrderFilter;

import org.springframework.data.domain.Pageable;

public interface OrderService {
    Page<Order> getWithPaginationByClient(Pageable pageable, OrderFilter filter, Long clientId);

    Page<Order> getWithPaginationBySeller(Pageable pageable, OrderFilter filter, Long sellerId);

    Page<Order> getWithPagination(Pageable pageable, OrderFilter filter, Long clientId, Long sellerId);
}
