package ru.fujitsu.cafeteria.db.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.db.MenuPosition;

import java.util.List;
import java.util.Optional;

public interface MenuPositionRepository extends JpaRepository<MenuPosition, Long>, JpaSpecificationExecutor<MenuPosition> {
    @Query(value = "SELECT EXISTS (SELECT 1 FROM stock_reservations WHERE active_menu_position_id = :id)", nativeQuery = true)
    boolean hasActiveReservations(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT mp FROM MenuPosition mp
            WHERE mp.cafeteria.id = :cafeteriaId
                AND (mp.product.id IN :productIds OR mp.id IN :positionIds)
            ORDER BY mp.id
            """)
    List<MenuPosition> lockPositions(@Param("cafeteriaId") Long cafeteriaId,
                                     @Param("productIds") List<Long> productIds,
                                     @Param("positionIds") List<Long> positionIds);

    @Query("""
            SELECT mp FROM MenuPosition mp
            WHERE mp.id = :id
                AND mp.cafeteria.id = :cafeteriaId
            """)
    Optional<MenuPosition> findByIdAndCafeteriaId(@Param("id") Long id,
                                                  @Param("cafeteriaId") Long cafeteriaId);

    @Transactional
    @Modifying
    @Query("""
            DELETE FROM MenuPosition mp
            WHERE mp.id = :id
                AND mp.cafeteria.id = :cafeteriaId
            """)
    void deleteByIdAndCafeteriaId(Long id, Long cafeteriaId);
}
