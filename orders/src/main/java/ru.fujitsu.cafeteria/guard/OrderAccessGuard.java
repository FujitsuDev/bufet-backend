package ru.fujitsu.cafeteria.guard;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import ru.fujitsu.cafeteria.client.CafeteriaClient;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.exception.OrderRequestException;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OrderAccessGuard {

    private final CafeteriaClient cafeterias;

    public void checkOwnership(Order order, UUID clientId) {
        if (!order.getClientId().equals(clientId)) {
            throw forbidden();
        }
    }

    public void checkSeller(Order order, UUID sellerId) {
        if (sellerId == null || !sellerId.equals(cafeterias.getInfoById(order.getCafeteriaId()).getSellerId())) {
            throw forbidden();
        }
    }

    private OrderRequestException forbidden() {
        return new OrderRequestException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Нет доступа к заказу");
    }
}
