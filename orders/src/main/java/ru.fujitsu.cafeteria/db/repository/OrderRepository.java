package ru.fujitsu.cafeteria.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ru.fujitsu.cafeteria.db.Order;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {
    boolean existsByIdAndClientId(Long id, Long userId);

    boolean existsByIdAndCafeteriaId(Long orderId, Long cafeteriaId);
}
