package ru.fujitsu.cafeteria.service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.db.OrderItem;
import ru.fujitsu.cafeteria.db.OrderPayment;
import ru.fujitsu.cafeteria.db.repository.OrderPaymentRepository;
import ru.fujitsu.cafeteria.db.repository.OrderRepository;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;
import ru.fujitsu.cafeteria.exception.InvalidOrderStatusUpdateException;
import ru.fujitsu.cafeteria.exception.OrderRequestException;
import ru.fujitsu.cafeteria.guard.OrderAccessGuard;
import ru.fujitsu.cafeteria.payment.PaymentGateway;
import ru.fujitsu.cafeteria.payment.PaymentGatewayException;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class OrderPaymentServiceTest {

    private static final long ORDER_ID = 10L;
    private static final UUID OWNER = UUID.randomUUID();
    private static final BigDecimal AMOUNT = new BigDecimal("125.50");

    private final Order order = new Order();
    private final OrderRepository orders = mock(OrderRepository.class);
    private final OrderPaymentRepository payments = mock(OrderPaymentRepository.class);
    private final PaymentGateway gateway = mock(PaymentGateway.class);
    private final ReservationService reservations = mock(ReservationService.class);
    private final PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
    private final UserPrincipal owner = principal(OWNER);
    private final OrderPaymentService service = service(Optional.of(gateway));

    private OrderPayment payment;

    @BeforeEach
    void setUp() {
        order.setId(ORDER_ID);
        order.setClientId(OWNER);
        var item = new OrderItem();
        item.setProductId(1L);
        item.setPricePerUnit(AMOUNT);
        item.setCount(1);
        order.addItems(List.of(item));
        when(manager.getTransaction(any())).thenAnswer(call -> new SimpleTransactionStatus());
        when(orders.lockById(ORDER_ID)).thenReturn(Optional.of(order));
        when(payments.findById(ORDER_ID)).thenAnswer(call -> Optional.ofNullable(payment));
        when(payments.save(any(OrderPayment.class))).thenAnswer(call -> payment = call.getArgument(0));
        doAnswer(call -> {
            payment = null;
            return null;
        }).when(payments).delete(any(OrderPayment.class));
    }

    @Test
    void chargesServerAmountOnceAndRejectsOtherBuyers() {
        assertError("FORBIDDEN", () -> service.pay(ORDER_ID, principal(UUID.randomUUID())));
        verifyNoInteractions(gateway);
        when(gateway.charge(any(), eq(AMOUNT))).thenReturn("payment-reference");

        service.pay(ORDER_ID, owner);
        service.pay(ORDER_ID, owner);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(payment.getPaymentReference()).isEqualTo("payment-reference");
        verify(gateway).charge(payment.getChargeKey(), AMOUNT);
        verifyNoInteractions(reservations);
    }

    @Test
    void retriesAnUncertainChargeWithTheSameKeyAndAmount() {
        when(gateway.charge(any(), eq(AMOUNT)))
                .thenThrow(new PaymentGatewayException(PaymentGatewayException.Outcome.UNKNOWN, "timeout"))
                .thenReturn("payment-reference");

        assertError("PAYMENT_UNAVAILABLE", () -> service.pay(ORDER_ID, owner));
        UUID key = payment.getChargeKey();
        assertThat(payment.getState()).isEqualTo(OrderPayment.State.CHARGE_PENDING);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.NOT_PAID);

        service.pay(ORDER_ID, owner);

        verify(gateway, times(2)).charge(key, AMOUNT);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void startsANewOperationAfterADefinitiveDecline() {
        when(gateway.charge(any(), eq(AMOUNT)))
                .thenThrow(new PaymentGatewayException(PaymentGatewayException.Outcome.DECLINED, "declined"))
                .thenReturn("payment-reference");

        assertError("PAYMENT_DECLINED", () -> service.pay(ORDER_ID, owner));
        assertThat(payment).isNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.NOT_PAID);
        service.pay(ORDER_ID, owner);

        var keys = ArgumentCaptor.forClass(UUID.class);
        verify(gateway, times(2)).charge(keys.capture(), eq(AMOUNT));
        assertThat(keys.getAllValues()).doesNotHaveDuplicates();
    }

    @Test
    void absenceOfProviderLeavesAnUnpaidOrderUntouchedAndAllowsPilotOrders() {
        var withoutGateway = service(Optional.empty());
        assertError("PAYMENT_UNAVAILABLE", () -> withoutGateway.pay(ORDER_ID, owner));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.NOT_PAID);

        order.setPaymentBypassed(true);
        order.updateStatus(OrderStatus.PAID);
        withoutGateway.pay(ORDER_ID, owner);
        assertError("PAYMENT_NOT_REFUNDABLE", () -> withoutGateway.refund(ORDER_ID));
        verify(payments, never()).save(any());
    }

    @Test
    void retriesUncertainRefundAndReleasesStockOnlyAfterSuccess() {
        when(gateway.charge(any(), eq(AMOUNT))).thenReturn("payment-reference");
        service.pay(ORDER_ID, owner);
        doThrow(new PaymentGatewayException(PaymentGatewayException.Outcome.UNKNOWN, "timeout"))
                .doNothing().when(gateway).refund(any(), eq("payment-reference"));

        assertError("PAYMENT_UNAVAILABLE", () -> service.refund(ORDER_ID));
        UUID key = payment.getRefundKey();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(payment.getState()).isEqualTo(OrderPayment.State.REFUND_PENDING);
        verifyNoInteractions(reservations);

        service.refund(ORDER_ID);
        service.refund(ORDER_ID);

        verify(gateway, times(2)).refund(key, "payment-reference");
        verify(reservations).release(order);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(payment.getState()).isEqualTo(OrderPayment.State.REFUNDED);
    }

    @Test
    void doesNotRefundCompletedOrders() {
        when(gateway.charge(any(), eq(AMOUNT))).thenReturn("payment-reference");
        service.pay(ORDER_ID, owner);
        order.updateStatus(OrderStatus.ACCEPTED);
        order.updateStatus(OrderStatus.READY);
        order.updateStatus(OrderStatus.DONE);

        assertThatThrownBy(() -> service.refund(ORDER_ID)).isInstanceOf(InvalidOrderStatusUpdateException.class);
        verify(gateway, never()).refund(any(), any());
        verifyNoInteractions(reservations);
    }

    private OrderPaymentService service(Optional<PaymentGateway> provider) {
        return new OrderPaymentService(orders, payments, new OrderAccessGuard(null), reservations, provider,
                new TransactionTemplate(manager), mock(EntityManager.class));
    }

    private static UserPrincipal principal(UUID id) {
        var principal = mock(UserPrincipal.class);
        when(principal.getId()).thenReturn(id);
        return principal;
    }

    private static void assertError(String code, Runnable operation) {
        assertThatThrownBy(operation::run).isInstanceOfSatisfying(OrderRequestException.class,
                error -> assertThat(error.getCode()).isEqualTo(code));
    }
}
