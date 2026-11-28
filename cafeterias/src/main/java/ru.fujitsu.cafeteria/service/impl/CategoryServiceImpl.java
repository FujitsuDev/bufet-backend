package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.db.Category;
import ru.fujitsu.cafeteria.db.repository.CategoryRepository;
import ru.fujitsu.cafeteria.db.repository.ProductRepository;
import ru.fujitsu.cafeteria.dto.category.CreateCategoryDto;
import ru.fujitsu.cafeteria.dto.category.UpdateCategoryDto;
import ru.fujitsu.cafeteria.mapper.CategoryMapper;
import ru.fujitsu.cafeteria.service.CategoryService;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CategoryServiceImpl implements CategoryService {

    CategoryRepository repository;
    CategoryMapper mapper;
    ProductRepository products;

    @Override
    public List<Category> findAll() {
        return repository.findAll();
    }

    @Override
    public void create(CreateCategoryDto dto) {
        repository.save(mapper.create(dto));
    }

    @Override
    public void update(Long id, UpdateCategoryDto dto) {
        Category category = repository.findById(id)
                .orElseThrow(EntityNotFoundException::new);

        mapper.update(category, dto);

        repository.save(category);
    }

    @Override
    public void delete(Long id) {
        Category category = repository.findById(id).orElseThrow(EntityNotFoundException::new);
        if (products.existsByCategoryId(id)) {
            throw new DataIntegrityViolationException("Category contains products");
        }
        repository.delete(category);
    }
}
