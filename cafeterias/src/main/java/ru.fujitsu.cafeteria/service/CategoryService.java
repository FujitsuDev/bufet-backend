package ru.fujitsu.cafeteria.service;

import ru.fujitsu.cafeteria.db.Category;
import ru.fujitsu.cafeteria.dto.category.CreateCategoryDto;
import ru.fujitsu.cafeteria.dto.category.UpdateCategoryDto;

import java.util.List;

public interface CategoryService {
    List<Category> findAll();

    void create(CreateCategoryDto dto);

    void update(Long id, UpdateCategoryDto dto);

    void delete(Long id);
}
