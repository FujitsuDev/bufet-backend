package ru.fujitsu.cafeteria.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.dto.product.CreateProductDto;
import ru.fujitsu.cafeteria.dto.product.ProductFilter;
import ru.fujitsu.cafeteria.dto.product.UpdateProductDto;

public interface ProductService {
    void create(CreateProductDto dto);

    void update(Long id, UpdateProductDto dto);

    void delete(Long id);

    Page<Product> getWithFilters(ProductFilter filter, Pageable pageable);
}
