package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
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
import ru.fujitsu.cafeteria.exception.OrderRequestException;
import ru.fujitsu.cafeteria.guard.OrderAccessGuard;
import ru.fujitsu.cafeteria.mapper.OrderItemMapper;
import ru.fujitsu.cafeteria.mapper.OrderMapper;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.service.OrderPaymentService;
import ru.fujitsu.cafeteria.service.OrderService;
import ru.fujitsu.cafeteria.service.ReservationService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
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
    ReservationService reservations;
    OrderPaymentService payments;
    JdbcTemplate jdbc;
    EntityManager entityManager;

    @NonFinal
    @Value("${cafeteria.orders.bypass-payment:false}")
    boolean bypassPayment;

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
        String key = dto.getIdempotencyKey();
        if (key != null) {
            if (key.isBlank() || key.length() > 255 || key.indexOf(0) >= 0) {
                throw new OrderRequestException(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY",
                        "Ключ должен содержать от 1 до 255 символов");
            }
            jdbc.queryForObject("SELECT 1 FROM pg_advisory_xact_lock(hashtextextended(?, 0))",
                    Integer.class, principal.getId() + ":" + key);
            Order existing = repository.findByClientIdAndIdempotencyKey(principal.getId(), key).orElse(null);
            if (existing != null) {
                return existing;
            }
        }

        if (dto.getCafeteriaId() == null) {
            throw new OrderRequestException(HttpStatus.BAD_REQUEST, "INVALID_CAFETERIA", "Укажите буфет");
        }
        CafeteriaShareDto cafeteria = cafeteriaClient.getInfoById(dto.getCafeteriaId());
        if (!cafeteria.isActive()) {
            throw new OrderRequestException(HttpStatus.CONFLICT, "CAFETERIA_INACTIVE", "Буфет не принимает заказы");
        }

        Order order = mapper.create(dto, principal);
        if (cafeteria.getAddress() != null) {
            order.setCafeteriaAddress(cafeteria.getAddress());
        } else {
            order.setCafeteriaAddress(Objects.requireNonNullElse(dto.getCafeteriaAddress(), ""));
        }
        order.setIdempotencyKey(key);
        List<OrderItem> items = dto.getItems() == null ? null : dto.getItems().stream()
                .map(item -> itemMapper.create(item, order))
                .toList();
        Order.validateItems(items);

        repository.save(order);
        reservations.synchronize(order, items);
        order.addItems(items);
        verifyTotal(dto.getExpectedTotal(), order);
        if (bypassPayment) {
            order.setPaymentBypassed(true);
            transition(order, OrderStatus.PAID);
        }

        return order;
    }

    @Override
    public void cancelByClient(Long id, UserPrincipal principal) {
        Order order = lockById(id);
        accessGuard.checkOwnership(order, principal.getId());
        cancel(order);
    }

    private void cancel(Order order) {
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return;
        }
        order.requireStatusTransition(OrderStatus.CANCELLED);
        payments.requireNoPendingOperation(order);
        if (!order.isPaymentBypassed() && order.getStatus() != OrderStatus.NOT_PAID) {
            throw new OrderRequestException(HttpStatus.CONFLICT, "PAID_ORDER_CANNOT_BE_CANCELLED",
                    "Оплаченный заказ можно отменить только через возврат оплаты");
        }
        transition(order, OrderStatus.CANCELLED);
    }

    @Override
    public Order findById(Long id) {
        return repository.findById(id)
                .orElseThrow(EntityNotFoundException::new);
    }

    @Override
    public void handOver(Long id, UserPrincipal principal) {
        Order order = lockById(id);
        accessGuard.checkSeller(order, principal.getId());
        payments.requireNoPendingOperation(order);
        transition(order, OrderStatus.DONE);
        order.setPickupTime(LocalDateTime.now());
    }

    @Override
    public void cancelBySeller(Long id, UserPrincipal principal) {
        Order order = lockById(id);
        accessGuard.checkSeller(order, principal.getId());
        cancel(order);
    }

    @Override
    public void update(Long id, UpdateOrderDto dto, UserPrincipal principal) {
        Order order = lockById(id);
        accessGuard.checkOwnership(order, principal.getId());
        payments.requireNoPendingOperation(order);
        List<OrderItem> newItems = itemMapper.toEntities(dto.getItems());
        order.validateItemUpdate(newItems);
        reservations.synchronize(order, newItems);
        order.updateItemList(newItems);
        verifyTotal(dto.getExpectedTotal(), order);
        entityManager.lock(order, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
    }

    @Override
    public void accept(Long id, UserPrincipal principal) {
        Order order = lockById(id);
        accessGuard.checkSeller(order, principal.getId());
        payments.requireNoPendingOperation(order);
        transition(order, OrderStatus.ACCEPTED);
    }

    @Override
    public void ready(Long id, UserPrincipal principal) {
        Order order = lockById(id);
        accessGuard.checkSeller(order, principal.getId());
        payments.requireNoPendingOperation(order);
        transition(order, OrderStatus.READY);
    }

    private void verifyTotal(BigDecimal expectedTotal, Order order) {
        if (expectedTotal != null && expectedTotal.compareTo(order.getTotalPrice()) != 0) {
            throw new OrderRequestException(HttpStatus.CONFLICT, "PRICE_CHANGED",
                    "Сумма заказа изменилась. Проверьте актуальные цены и подтвердите заказ снова.");
        }
    }

    private Order lockById(Long id) {
        return repository.lockById(id).orElseThrow(EntityNotFoundException::new);
    }

    private void transition(Order order, OrderStatus status) {
        order.updateStatus(status);
        if (status == OrderStatus.CANCELLED) {
            reservations.release(order);
        } else if (status == OrderStatus.DONE) {
            reservations.commit(order);
        }
    }
}
