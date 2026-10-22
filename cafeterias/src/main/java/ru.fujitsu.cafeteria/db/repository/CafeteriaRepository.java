package ru.fujitsu.cafeteria.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.db.Cafeteria;

import java.util.Optional;
import java.util.UUID;

public interface CafeteriaRepository extends JpaRepository<Cafeteria, Long> {

    @Transactional
    @Modifying
    @Query("UPDATE Cafeteria c SET c.isActive = :newActiveState WHERE c.id = :id")
    void updateIsActiveById(@Param("id") Long id, @Param("newActiveState") boolean newIsActive);

    Optional<Cafeteria> findBySellerId(UUID sellerId);
}
