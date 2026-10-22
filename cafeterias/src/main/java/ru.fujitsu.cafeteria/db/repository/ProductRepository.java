package ru.fujitsu.cafeteria.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import ru.fujitsu.cafeteria.db.Product;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    @Query("""
            SELECT p FROM Product p
            JOIN FETCH Category c ON p.category.id = c.id
            WHERE p.id IN :ids
            """)
    List<Product> findAllByIdWithCategory(List<Long> ids);
}
