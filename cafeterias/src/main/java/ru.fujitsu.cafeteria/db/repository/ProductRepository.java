package ru.fujitsu.cafeteria.db.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.fujitsu.cafeteria.db.Product;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    boolean existsByCategoryId(Long categoryId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findForUpdate(@Param("id") Long id);

    @Query("SELECT count(mp) > 0 FROM MenuPosition mp WHERE mp.product.id = :id")
    boolean hasMenuPositions(Long id);

    @Query("""
            SELECT p FROM Product p
            JOIN FETCH Category c ON p.category.id = c.id
            WHERE p.id IN :ids
            """)
    List<Product> findAllByIdWithCategory(List<Long> ids);
}
