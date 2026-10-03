package ru.fujitsu.cafeteria.controller.cafeteria;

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

@RestController
@RequestMapping("cafeterias/{cafeteriaId}/menu-positions")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class MenuPositionsController {

    MenuPositionService service;
    MenuPositionMapper mapper;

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
