package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.client.CafeteriaClient;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.db.OrderItem;
import ru.fujitsu.cafeteria.db.repository.OrderRepository;
import ru.fujitsu.cafeteria.db.specification.OrderSpecification;
import ru.fujitsu.cafeteria.dto.filter.OrderFilter;
import ru.fujitsu.cafeteria.dto.order.CreateOrderDto;
import ru.fujitsu.cafeteria.dto.order.UpdateOrderDto;
import ru.fujitsu.cafeteria.dto.share.CafeteriaShareDto;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;
import ru.fujitsu.cafeteria.exception.OrderAlreadyPaidException;
import ru.fujitsu.cafeteria.guard.OrderAccessGuard;
import ru.fujitsu.cafeteria.mapper.OrderItemMapper;
import ru.fujitsu.cafeteria.mapper.OrderMapper;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.service.OrderService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderServiceImpl implements OrderService {

    CafeteriaClient cafeteriaClient;

    OrderRepository repository;
    OrderMapper mapper;
    OrderItemMapper itemMapper;
    OrderAccessGuard accessGuard;

    @Override
    public Page<Order> getWithPaginationBySeller(Pageable pageable, OrderFilter filter, UUID sellerId) {
        CafeteriaShareDto cafeteriaInfo = cafeteriaClient.getInfoBySellerId(sellerId);

        return getWithPagination(pageable, filter, null, cafeteriaInfo.getId());
    }

    @Override
    public Page<Order> getWithPaginationByClient(Pageable pageable, OrderFilter filter, UUID clientId) {
        return getWithPagination(pageable, filter, clientId, null);
    }

    @Override
    public Page<Order> getWithPagination(Pageable pageable, OrderFilter filter, UUID clientId, Long cafeteriaId) {
        return repository.findAll(OrderSpecification.formSpecification(filter, clientId, cafeteriaId), pageable);
    }

    @Override
    public Order create(CreateOrderDto dto, UserPrincipal principal) {
        Order order = mapper.create(dto, principal);

        List<OrderItem> items = itemMapper.create(dto.getItems(), order);

        order.addItems(items);

        return repository.save(order);
    }

    @Override
    public void cancelByClient(Long id, UserPrincipal principal) {
        accessGuard.checkOwnership(id, principal.getId());

        cancelById(id);
    }

    @Override
    public void cancelById(Long id) {
        Order order = findById(id);

        if(order.getStatus() == OrderStatus.NOT_PAID) {
            repository.deleteById(id);
        } else {
            order.updateStatus(OrderStatus.CANCELLED);
        }

    }

    @Override
    public Order findById(Long id) {
        return repository.findById(id)
                .orElseThrow(EntityNotFoundException::new);
    }

    @Override
    public void handOver(Long id, UserPrincipal principal) {
        accessGuard.checkOrderCafeteria(principal.getCafeteriaId(), id);

        Order order = findById(id);

        order.setPickupTime(LocalDateTime.now());
        order.updateStatus(OrderStatus.DONE);

        repository.save(order);
    }

    @Override
    public void cancelBySeller(Long id, UserPrincipal principal) {
        accessGuard.checkOrderCafeteria(principal.getCafeteriaId(), id);

        cancelById(id);
    }

    @Override
    public void update(Long id, UpdateOrderDto dto, UserPrincipal principal) {
        accessGuard.checkOwnership(id, principal.getId());

        Order order = findById(id);
        if (!OrderStatus.updatableStatuses.contains(order.getStatus())) {
            throw new OrderAlreadyPaidException("Обновление невозможно. Заказ уже оплачен");
        }

        List<OrderItem> newItems = itemMapper.toEntities(dto.getItems());

        order.updateItemList(newItems);

        repository.save(order);
    }

    @Override
    public void accept(Long id, UserPrincipal principal) {
        accessGuard.checkOrderCafeteria(id, principal.getCafeteriaId());

        Order order = findById(id);

        order.updateStatus(OrderStatus.ACCEPTED);

        repository.save(order);
    }

    @Override
    public void ready(Long id, UserPrincipal principal) {
        accessGuard.checkOrderCafeteria(id, principal.getCafeteriaId());

        Order order = findById(id);

        order.updateStatus(OrderStatus.READY);

        repository.save(order);
    }
}
