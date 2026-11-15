package ru.fujitsu.cafeteria.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.fujitsu.cafeteria.db.StockReservation;
import ru.fujitsu.cafeteria.db.StockReservation.State;

import java.util.List;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {
    List<StockReservation> findByOrderIdAndState(Long orderId, State state);
}
