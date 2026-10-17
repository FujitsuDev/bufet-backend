package ru.fujitsu.cafeteria.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.db.MenuPosition;

import java.util.Optional;

public interface MenuPositionRepository extends JpaRepository<MenuPosition, Long>, JpaSpecificationExecutor<MenuPosition> {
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
