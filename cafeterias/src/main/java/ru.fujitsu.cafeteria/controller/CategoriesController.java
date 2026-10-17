package ru.fujitsu.cafeteria.controller;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.fujitsu.cafeteria.dto.category.CategoryDto;
import ru.fujitsu.cafeteria.mapper.CategoryMapper;
import ru.fujitsu.cafeteria.service.CategoryService;

import java.util.List;

@RestController
@RequestMapping("categories")
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PACKAGE)
public class CategoriesController {

    CategoryService service;

    CategoryMapper mapper;

    @GetMapping
    public List<CategoryDto> getAll() {
        return mapper.toDtos(service.findAll());
    }

}
