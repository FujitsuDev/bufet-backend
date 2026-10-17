package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.guard.OrderAccessGuard;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.client.CafeteriaClient;
import ru.fujitsu.cafeteria.client.ProductClient;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.db.OrderItem;
import ru.fujitsu.cafeteria.db.repository.OrderRepository;
import ru.fujitsu.cafeteria.db.specification.OrderSpecification;
import ru.fujitsu.cafeteria.dto.CafeteriaInfoDto;
import ru.fujitsu.cafeteria.dto.filter.OrderFilter;
import ru.fujitsu.cafeteria.dto.order.CreateOrderDto;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;
import ru.fujitsu.cafeteria.mapper.OrderItemMapper;
import ru.fujitsu.cafeteria.mapper.OrderMapper;
import ru.fujitsu.cafeteria.service.OrderService;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public class OrderServiceImpl implements OrderService {

    CafeteriaClient cafeteriaClient;

    OrderRepository repository;
    OrderMapper mapper;
    OrderItemMapper itemMapper;
    OrderAccessGuard accessGuard;

    @Override
    public Page<Order> getWithPaginationBySeller(Pageable pageable, OrderFilter filter, Long sellerId) {
        CafeteriaInfoDto cafeteriaInfo = cafeteriaClient.getInfoBySellerId(sellerId);
        return getWithPagination(pageable, filter, null, cafeteriaInfo.getId());
    }

    @Override
    public Page<Order> getWithPaginationByClient(Pageable pageable, OrderFilter filter, Long clientId) {
        return getWithPagination(pageable, filter, clientId, null);
    }

    @Override
    public Page<Order> getWithPagination(Pageable pageable, OrderFilter filter, Long clientId, Long cafeteriaId) {
        return repository.findAll(OrderSpecification.formSpecification(filter, clientId, cafeteriaId), pageable);
    }

    @Override
    public Order create(CreateOrderDto dto, UserPrincipal principal) {
        Order order = mapper.create(dto, principal);

        List<OrderItem> items = itemMapper.create(dto.getItems(), order);

        order.getItems().addAll(items);

        return repository.save(order);
    }

    @Override
    public void cancelByClient(Long id, UserPrincipal principal) {
        accessGuard.checkOwnership(principal.getUserId(), id);

        cancelById(id);
    }

    @Override
    public void cancelById(Long id) {
        Order order = findById(id);

        if(order.getStatus() == OrderStatus.NOT_PAID) {
            repository.deleteById(id);
        } else {
            order.setStatus(OrderStatus.CANCELLED);
        }

    }

    @Override
    public Order findById(Long id) {
        return repository.findById(id)
                .orElseThrow(EntityNotFoundException::new);
    }

    @Override
    public void handOver(Long id, UserPrincipal principal) {

    }

    @Override
    public void cancelBySeller(Long id, UserPrincipal principal) {

    }
}
