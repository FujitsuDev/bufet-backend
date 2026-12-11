package ru.fujitsu.cafeteria.controller.cafeteria.seller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.CreateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.product.ProductFilter;
import ru.fujitsu.cafeteria.dto.product.ProductListDto;
import ru.fujitsu.cafeteria.mapper.ProductMapper;
import ru.fujitsu.cafeteria.service.ProductService;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.service.MenuPositionService;

@Tag(
        name = "API Продавцов"
)
@RestController
@RequestMapping("seller/my-cafeteria/menu-positions")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class SellerMenuPositionsController {

    MenuPositionService service;
    ProductService products;
    ProductMapper productMapper;

    @GetMapping("/catalog")
    public Page<ProductListDto> getCatalog(ProductFilter filter, Pageable pageable) {
        return products.getWithFilters(filter, pageable).map(productMapper::toListDto);
    }

    @Operation(
            summary = "Создание позиции меню"
    )
    @PostMapping
    public void create(
            @Valid @RequestBody CreateMenuPositionDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.create(principal.getId(), dto);
    }

    @Operation(
            summary = "Обновление позиции меню"
    )
    @PutMapping("{id}")
    public void update(
            @PathVariable(name = "id") Long id,
            @Valid @RequestBody UpdateMenuPositionDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.update(id, principal.getId(), dto);
    }

    @Operation(
            summary = "Удаление позиции меню"
    )
    @DeleteMapping("{id}")
    public void delete(
            @PathVariable(name = "id") Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.delete(id, principal.getId());
    }
}
