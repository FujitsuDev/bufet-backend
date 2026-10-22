package ru.fujitsu.cafeteria.controller.cafeteria.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.dto.category.CreateCategoryDto;
import ru.fujitsu.cafeteria.dto.category.UpdateCategoryDto;
import ru.fujitsu.cafeteria.dto.product.CreateProductDto;
import ru.fujitsu.cafeteria.dto.product.ProductFilter;
import ru.fujitsu.cafeteria.dto.product.ProductListDto;
import ru.fujitsu.cafeteria.dto.product.UpdateProductDto;
import ru.fujitsu.cafeteria.mapper.ProductMapper;
import ru.fujitsu.cafeteria.service.ProductService;

@Tag(
        name = "API Админов"
)
@RestController
@RequestMapping("admin/products")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class AdminProductController {

    ProductService service;
    ProductMapper mapper;

    @Operation(
            summary = "Справочник продуктов"
    )
    @GetMapping
    public Page<ProductListDto> getAllWithFilters(
            ProductFilter filter,
            Pageable pageable
    ) {
        return service.getWithFilters(filter, pageable)
                .map(mapper::toListDto);
    }

    @Operation(
            summary = "Создать запись продукта"
    )
    @PostMapping
    public void create(
            @RequestBody CreateProductDto dto
    ) {
        service.create(dto);
    }

    @Operation(
            summary = "Обновить запись продукта"
    )
    @PutMapping("{id}")
    public void update(
            @PathVariable Long id,
            @RequestBody UpdateProductDto dto
    ) {
        service.update(id, dto);
    }

    @Operation(
            summary = "Удалить запись продукта"
    )
    @DeleteMapping("{id}")
    public void delete(
            @PathVariable Long id
    ) {
        service.delete(id);
    }

}
