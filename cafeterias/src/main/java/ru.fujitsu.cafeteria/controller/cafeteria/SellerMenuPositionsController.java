package ru.fujitsu.cafeteria.controller.cafeteria;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.CreateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto;
import ru.fujitsu.cafeteria.mapper.MenuPositionMapper;
import ru.fujitsu.cafeteria.service.MenuPositionService;

@RestController
//todo убрать cafeteriaId с урлы. Буфет, к которому приклеплён продавец, будет браться из бд по id продавца
@RequestMapping("seller/cafeterias/{cafeteriaId}/menu-positions")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class SellerMenuPositionsController {

    MenuPositionService service;
    MenuPositionMapper mapper;

    @PostMapping
    public void create(
            @PathVariable Long cafeteriaId,
            @RequestBody CreateMenuPositionDto dto
    ) {
        service.create(cafeteriaId, dto);
    }

    @PutMapping("{menuPositionId}")
    public void update(
            @PathVariable Long menuPositionId,
            @RequestBody UpdateMenuPositionDto dto
    ) {
        service.update(menuPositionId, dto);
    }

    @DeleteMapping("{menuPositionId}")
    public void delete(@PathVariable Long menuPositionId) {
        service.delete(menuPositionId);
    }
}
