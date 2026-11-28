package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.db.Category;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.db.repository.CategoryRepository;
import ru.fujitsu.cafeteria.db.repository.ProductRepository;
import ru.fujitsu.cafeteria.db.specification.ProductSpecification;
import ru.fujitsu.cafeteria.dto.product.CreateProductDto;
import ru.fujitsu.cafeteria.dto.product.ProductFilter;
import ru.fujitsu.cafeteria.dto.product.UpdateProductDto;
import ru.fujitsu.cafeteria.mapper.ProductMapper;
import ru.fujitsu.cafeteria.service.ProductService;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProductServiceImpl implements ProductService {

    ProductRepository repository;
    ProductMapper mapper;

    CategoryRepository categoryRepository;

    @Override
    public void create(CreateProductDto dto) {
        Category category = categoryRepository.findById(dto.getCategoryId()).orElseThrow(EntityNotFoundException::new);

        repository.save(mapper.create(dto, category));
    }

    @Override
    public void update(Long id, UpdateProductDto dto) {
        Product product = repository.findById(id)
                .orElseThrow(EntityNotFoundException::new);

        Category category = categoryRepository.findById(dto.getCategoryId()).orElseThrow(EntityNotFoundException::new);

        mapper.update(product, category, dto);

        repository.save(product);
    }

    @Override
    public void delete(Long id) {
        Product product = repository.findById(id).orElseThrow(EntityNotFoundException::new);
        if (repository.hasMenuPositions(id)) {
            throw new DataIntegrityViolationException("Product is used by menu positions");
        }
        repository.delete(product);
    }

    @Override
    public Page<Product> getWithFilters(ProductFilter filter, Pageable pageable) {
        return repository.findAll(ProductSpecification.formSpecification(filter), pageable);
    }

}
