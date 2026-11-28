package ru.fujitsu.cafeteria.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.client.MenuStockClient.Position;
import ru.fujitsu.cafeteria.client.MenuStockClient;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.db.OrderItem;
import ru.fujitsu.cafeteria.db.StockReservation.State;
import ru.fujitsu.cafeteria.db.StockReservation;
import ru.fujitsu.cafeteria.db.repository.StockReservationRepository;
import ru.fujitsu.cafeteria.exception.OrderRequestException.StockShortage;
import ru.fujitsu.cafeteria.exception.OrderRequestException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class ReservationService {

    private final MenuStockClient stock;
    private final StockReservationRepository reservations;

    public void synchronize(Order order, List<OrderItem> desiredItems) {
        Map<Long, StockReservation> active = activeReservations(order);
        Map<Long, OrderItem> desiredByProduct = desiredItems.stream()
                .collect(Collectors.toMap(OrderItem::getProductId, Function.identity()));
        List<Position> positions = stock.lockPositions(order.getCafeteriaId(), desiredByProduct.keySet(), active.keySet());
        Map<Long, Position> positionsByProduct = positions.stream()
                .collect(Collectors.toMap(Position::productId, Function.identity()));

        for (OrderItem item : desiredItems) {
            Position position = positionsByProduct.get(item.getProductId());
            if (position == null) {
                throw new OrderRequestException(HttpStatus.NOT_FOUND, "MENU_POSITION_NOT_FOUND",
                        "Продукт отсутствует в меню буфета: " + item.getProductId());
            }
            if (item.getId() == null) {
                applySnapshot(item, position);
            }
        }

        reconcile(order, active, desiredByProduct, positions);
    }

    public void release(Order order) {
        Map<Long, StockReservation> active = activeReservations(order);
        List<Position> positions = stock.lockPositions(order.getCafeteriaId(), List.of(), active.keySet());
        reconcile(order, active, Map.of(), positions);
    }

    public void commit(Order order) {
        activeReservations(order).values().forEach(StockReservation::commit);
    }

    private Map<Long, StockReservation> activeReservations(Order order) {
        return reservations.findByOrderIdAndState(order.getId(), State.ACTIVE).stream()
                .collect(Collectors.toMap(StockReservation::getMenuPositionId, Function.identity()));
    }

    private void reconcile(Order order, Map<Long, StockReservation> active, Map<Long, OrderItem> desiredByProduct,
                           List<Position> positions) {
        List<StockShortage> shortages = new ArrayList<>();
        Map<Long, Integer> newCounts = new LinkedHashMap<>();
        List<StockReservation> newReservations = new ArrayList<>();
        boolean replacingReservation = false;

        for (Position position : positions) {
            StockReservation existing = active.get(position.id());
            OrderItem desired = desiredByProduct.get(position.productId());
            int previous = existing == null ? 0 : existing.getQuantity();
            int requested = desired == null ? 0 : desired.getCount();
            int delta = requested - previous;

            if (delta > position.availableCount()) {
                shortages.add(new StockShortage(position.id(), position.productId(), delta, position.availableCount()));
                continue;
            }
            if (delta != 0) {
                newCounts.put(position.id(), availableAfterDelta(position, delta));
            }

            if (requested == 0) {
                existing.release();
            } else if (desired.getId() == null) {
                if (existing != null) {
                    existing.release();
                    replacingReservation = true;
                }
                newReservations.add(new StockReservation(order.getId(), position.id(), requested));
            } else if (delta != 0) {
                existing.changeQuantity(requested);
            }
        }

        if (!shortages.isEmpty()) {
            throw new OrderRequestException(shortages);
        }

        stock.setAvailableCounts(newCounts);
        if (replacingReservation) {
            // Release the previous row before inserting its replacement into the partial unique index.
            reservations.flush();
        }
        reservations.saveAll(newReservations);
    }

    private int availableAfterDelta(Position position, int delta) {
        long count = (long) position.availableCount() - delta;
        if (count > Integer.MAX_VALUE) {
            throw new OrderRequestException(HttpStatus.CONFLICT, "CONFLICT",
                    "Возврат превышает допустимый остаток позиции меню: " + position.id());
        }
        return (int) count;
    }

    private void applySnapshot(OrderItem item, Position position) {
        if (position.pricePerUnit() == null || position.pricePerUnit().signum() <= 0) {
            throw new OrderRequestException(HttpStatus.CONFLICT, "MENU_POSITION_NOT_ORDERABLE",
                    "Для позиции меню не указана цена: " + position.id());
        }
        item.setMenuPositionId(position.id());
        item.setPricePerUnit(position.pricePerUnit());
        item.setProductName(Objects.requireNonNullElse(position.productName(), ""));
    }
}
