package ru.fujitsu.cafeteria.controller.cafeteria;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.MenuPositionCardDto;
import ru.fujitsu.cafeteria.dto.filter.MenuPositionFilter;
import ru.fujitsu.cafeteria.mapper.MenuPositionMapper;
import ru.fujitsu.cafeteria.service.MenuPositionService;

@Tag(
        name = "Публичное API"
)
@RestController
@RequestMapping("cafeterias/{cafeteriaId}/menu-positions")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class MenuPositionsController {

    MenuPositionService service;
    MenuPositionMapper mapper;

    @Operation(
            summary = "Получить меню выбранного буфета"
    )
    @GetMapping
    public Page<MenuPositionCardDto> getAllWithPagination(
            @PathVariable Long cafeteriaId,
            @RequestParam Pageable page,
            @RequestParam(required = false) MenuPositionFilter filter
    ) {
        return service.findAll(cafeteriaId, page, filter)
                .map(mapper::toDto);
    }

}
