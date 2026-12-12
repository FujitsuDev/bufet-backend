package ru.fujitsu.cafeteria.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.db.OrderPayment;
import ru.fujitsu.cafeteria.db.repository.OrderPaymentRepository;
import ru.fujitsu.cafeteria.db.repository.OrderRepository;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;
import ru.fujitsu.cafeteria.exception.OrderRequestException;
import ru.fujitsu.cafeteria.guard.OrderAccessGuard;
import ru.fujitsu.cafeteria.payment.PaymentGateway;
import ru.fujitsu.cafeteria.payment.PaymentGatewayException;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ru.fujitsu.cafeteria.db.OrderPayment.State.*;

@Service
@RequiredArgsConstructor
public class OrderPaymentService {

    private final OrderRepository orders;
    private final OrderPaymentRepository payments;
    private final OrderAccessGuard access;
    private final ReservationService reservations;
    private final Optional<PaymentGateway> gateway;
    private final TransactionTemplate transactions;
    private final EntityManager entityManager;

    @Transactional(propagation = Propagation.NEVER)
    public void pay(Long orderId, UserPrincipal principal) {
        // Commit the key and amount before contacting the gateway so retries survive a rollback.
        UUID key = transactions.execute(status -> prepareCharge(orderId, principal));
        if (key != null) {
            rejectIfDeclined(transactions.execute(status -> charge(orderId, key)));
        }
    }

    @Transactional(propagation = Propagation.NEVER)
    public void refund(Long orderId) {
        UUID key = transactions.execute(status -> prepareRefund(orderId));
        if (key != null) {
            rejectIfDeclined(transactions.execute(status -> refund(orderId, key)));
        }
    }

    // Call while holding the order lock, which also serializes gateway operations.
    public void requireNoPendingOperation(Order order) {
        if (payments.existsByOrderIdAndStateIn(order.getId(), Set.of(CHARGE_PENDING, REFUND_PENDING))) {
            throw conflict("PAYMENT_IN_PROGRESS", "Платёжная операция ещё не завершена");
        }
    }

    private UUID prepareCharge(Long orderId, UserPrincipal principal) {
        Order order = lockOrder(orderId);
        access.checkOwnership(order, principal.getId());
        if (order.getStatus() == OrderStatus.CANCELLED) {
            order.requireStatusTransition(OrderStatus.PAID);
        }
        OrderPayment payment = payments.findById(orderId).orElse(null);
        if (order.isPaymentBypassed() || (payment != null && payment.getState() == CHARGED)) {
            return null;
        }
        order.requireStatusTransition(OrderStatus.PAID);
        requireGateway();
        if (payment == null) {
            if (order.getTotalPrice().signum() <= 0) {
                throw conflict("INVALID_PAYMENT_AMOUNT", "Сумма оплаты должна быть положительной");
            }
            payment = payments.save(new OrderPayment(orderId, order.getTotalPrice()));
        }
        return payment.getChargeKey();
    }

    private boolean charge(Long orderId, UUID key) {
        Order order = lockOrder(orderId);
        OrderPayment payment = payments.findById(orderId).orElse(null);
        if (payment == null || !key.equals(payment.getChargeKey())) {
            return false;
        }
        if (payment.getState() != CHARGE_PENDING) {
            return true;
        }
        String reference;
        try {
            reference = requireGateway().charge(key, payment.getAmount());
        } catch (PaymentGatewayException error) {
            requireDefinitiveDecline(error);
            payments.delete(payment);
            return false;
        }
        if (reference == null || reference.isBlank() || reference.length() > 255 || reference.indexOf(0) >= 0) {
            throw unavailable("Провайдер не вернул корректный идентификатор оплаты");
        }
        payment.confirmCharge(reference);
        order.updateStatus(OrderStatus.PAID);
        return true;
    }

    private UUID prepareRefund(Long orderId) {
        Order order = lockOrder(orderId);
        OrderPayment payment = payments.findById(orderId).orElse(null);
        if (payment != null && payment.getState() == REFUNDED) {
            return null;
        }
        if (payment == null || payment.getState() == CHARGE_PENDING) {
            throw conflict("PAYMENT_NOT_REFUNDABLE", "У заказа нет подтверждённой оплаты для возврата");
        }
        order.requireStatusTransition(OrderStatus.CANCELLED);
        requireGateway();
        if (payment.getState() == CHARGED) {
            payment.prepareRefund();
        }
        return payment.getRefundKey();
    }

    private boolean refund(Long orderId, UUID key) {
        Order order = lockOrder(orderId);
        OrderPayment payment = payments.findById(orderId).orElseThrow(EntityNotFoundException::new);
        if (!key.equals(payment.getRefundKey())) {
            return false;
        }
        if (payment.getState() == REFUNDED) {
            return true;
        }
        try {
            requireGateway().refund(key, payment.getPaymentReference());
        } catch (PaymentGatewayException error) {
            requireDefinitiveDecline(error);
            payment.rejectRefund();
            return false;
        }
        payment.confirmRefund();
        order.updateStatus(OrderStatus.CANCELLED);
        reservations.release(order);
        return true;
    }

    private Order lockOrder(Long orderId) {
        // Open EntityManager in View can retain entities from the previous transaction.
        entityManager.clear();
        return orders.lockById(orderId).orElseThrow(EntityNotFoundException::new);
    }

    private PaymentGateway requireGateway() {
        return gateway.orElseThrow(() -> unavailable("Платёжный провайдер не настроен"));
    }

    private void requireDefinitiveDecline(PaymentGatewayException error) {
        if (error.getOutcome() != PaymentGatewayException.Outcome.DECLINED) {
            throw unavailable("Нет подтверждения платёжной операции. Повторите запрос");
        }
    }

    private void rejectIfDeclined(Boolean accepted) {
        if (Boolean.FALSE.equals(accepted)) {
            throw new OrderRequestException(HttpStatus.PAYMENT_REQUIRED, "PAYMENT_DECLINED",
                    "Платёжный провайдер отклонил операцию");
        }
    }

    private OrderRequestException unavailable(String message) {
        return new OrderRequestException(HttpStatus.SERVICE_UNAVAILABLE, "PAYMENT_UNAVAILABLE", message);
    }

    private OrderRequestException conflict(String code, String message) {
        return new OrderRequestException(HttpStatus.CONFLICT, code, message);
    }
}
