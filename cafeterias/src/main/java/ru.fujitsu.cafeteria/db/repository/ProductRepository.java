package ru.fujitsu.cafeteria.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.fujitsu.cafeteria.db.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
