package ru.fujitsu.cafeteria.db.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.db.Cafeteria;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CafeteriaRepository extends JpaRepository<Cafeteria, Long> {

    @Transactional
    @Modifying
    @Query("UPDATE Cafeteria c SET c.isActive = :newActiveState WHERE c.id = :id")
    void updateIsActiveById(@Param("id") Long id, @Param("newActiveState") boolean newIsActive);

    @Query("SELECT c FROM Cafeteria c WHERE :sellerId MEMBER OF c.sellerIds")
    Optional<Cafeteria> findBySellerId(@Param("sellerId") UUID sellerId);

    List<Cafeteria> findAllByIsActiveTrue();

    @EntityGraph(attributePaths = "sellerIds")
    List<Cafeteria> findAllByOrderByTitleAscIdAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cafeteria c WHERE c.id = :id")
    Optional<Cafeteria> lockById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cafeteria c WHERE :sellerId MEMBER OF c.sellerIds")
    Optional<Cafeteria> lockBySellerId(@Param("sellerId") UUID sellerId);

    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM cafeteria_sellers
            WHERE cafeteria_id = :cafeteriaId AND seller_id = :sellerId)
            """, nativeQuery = true)
    boolean hasSeller(@Param("cafeteriaId") Long cafeteriaId, @Param("sellerId") UUID sellerId);

    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM stock_reservations sr
            JOIN menu_positions mp ON mp.id = sr.active_menu_position_id
            WHERE mp.cafeteria_id = :id)
            """, nativeQuery = true)
    boolean hasActiveReservations(@Param("id") Long id);
}
