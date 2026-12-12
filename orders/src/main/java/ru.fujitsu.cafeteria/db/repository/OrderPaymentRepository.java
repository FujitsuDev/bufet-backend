package ru.fujitsu.cafeteria.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.fujitsu.cafeteria.db.OrderPayment;

import java.util.Collection;

public interface OrderPaymentRepository extends JpaRepository<OrderPayment, Long> {
    boolean existsByOrderIdAndStateIn(Long orderId, Collection<OrderPayment.State> states);
}
