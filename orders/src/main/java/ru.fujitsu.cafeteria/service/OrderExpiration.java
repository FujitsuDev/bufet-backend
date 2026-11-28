package ru.fujitsu.cafeteria.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.db.repository.OrderRepository;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;
import java.time.Clock;

@Service
@RequiredArgsConstructor
public class OrderExpiration {
    private final OrderRepository orders;
    private final ReservationService reservations;
    private final Clock orderClock;

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean expireIfDue(Order order) {
        if (order.getStatus() != OrderStatus.NOT_PAID || orderClock.instant().isBefore(order.getExpiresAt())) {
            return false;
        }
        order.updateStatus(OrderStatus.CANCELLED);
        reservations.release(order);
        return true;
    }

    @Transactional
    public void expire(Long id) {
        orders.lockById(id).ifPresent(this::expireIfDue);
    }
}
