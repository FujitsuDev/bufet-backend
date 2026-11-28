package ru.fujitsu.cafeteria.controller.cafeteria.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.dto.category.CreateCategoryDto;
import ru.fujitsu.cafeteria.dto.category.UpdateCategoryDto;
import ru.fujitsu.cafeteria.service.CategoryService;

@Tag(
        name = "API Админов"
)
@RestController
@RequestMapping("admin/categories")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class AdminCategoriesController {

    CategoryService service;

    @Operation(
            summary = "Создать категорию"
    )
    @PostMapping
    public void create(
            @Valid @RequestBody CreateCategoryDto dto
    ) {
        service.create(dto);
    }

    @Operation(
            summary = "Обновить категорию"
    )
    @PutMapping("{id}")
    public void update(
            @PathVariable(name = "id") Long id,
            @Valid @RequestBody UpdateCategoryDto dto
    ) {
        service.update(id, dto);
    }

    @Operation(
            summary = "Удалить категорию"
    )
    @DeleteMapping("{id}")
    public void delete(
            @PathVariable(name = "id") Long id
    ) {
        service.delete(id);
    }
}
