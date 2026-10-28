package ru.fujitsu.cafeteria.controller.cafeteria.seller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.CreateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto;
import ru.fujitsu.cafeteria.mapper.MenuPositionMapper;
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
    MenuPositionMapper mapper;

    @Operation(
            summary = "Создание позиции меню"
    )
    @PostMapping
    public void create(
            @RequestBody CreateMenuPositionDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.create(principal.getCafeteriaId(), dto);
    }

    @Operation(
            summary = "Обновление позиции меню"
    )
    @PutMapping("{id}")
    public void update(
            @PathVariable(name = "id") Long id,
            @RequestBody UpdateMenuPositionDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.update(id, principal.getCafeteriaId(), dto);
    }

    @Operation(
            summary = "Удаление позиции меню"
    )
    @DeleteMapping("{id}")
    public void delete(
            @PathVariable(name = "id") Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.delete(id, principal.getCafeteriaId());
    }
}
