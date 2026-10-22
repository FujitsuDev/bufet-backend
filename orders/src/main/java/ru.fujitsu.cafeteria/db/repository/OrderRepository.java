package ru.fujitsu.cafeteria.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ru.fujitsu.cafeteria.db.Order;

import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {
    boolean existsByIdAndClientId(Long id, UUID userId);

    boolean existsByIdAndCafeteriaId(Long orderId, Long cafeteriaId);
}
