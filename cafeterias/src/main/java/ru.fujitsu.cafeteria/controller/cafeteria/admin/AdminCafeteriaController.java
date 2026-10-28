package ru.fujitsu.cafeteria.controller.cafeteria.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.dto.cafeteria.ChangeSellerDto;
import ru.fujitsu.cafeteria.dto.cafeteria.CreateCafeteriaDto;
import ru.fujitsu.cafeteria.dto.cafeteria.UpdateCafeteriaDto;
import ru.fujitsu.cafeteria.service.CafeteriaService;

@Tag(
        name = "API Админов"
)
@RestController
@RequestMapping("admin/cafeterias")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class AdminCafeteriaController {

    CafeteriaService service;

    @Operation(
            summary = "Создать буфет"
    )
    @PostMapping
    public void create(
            @RequestBody CreateCafeteriaDto dto
    ) {
        service.create(dto);
    }

    @Operation(
            summary = "Обновить буфет"
    )
    @PutMapping("{id}")
    public void update(
            @PathVariable Long id,
            @RequestBody UpdateCafeteriaDto dto
    ) {
        service.update(id, dto);
    }

    @Operation(
            summary = "Удалить буфет"
    )
    @DeleteMapping("{id}")
    public void delete(
            @PathVariable Long id
    ) {
        service.deleteById(id);
    }

    @Operation(
            summary = "Деактивировать буфет"
    )
    @PatchMapping("{id}")
    public void deactivate(
            @PathVariable Long id
    ) {
        service.deactivate(id);
    }

    @Operation(
            summary = "Сменить продавца"
    )
    @PatchMapping("{id}/change-seller")
    public void changeSeller(
            @PathVariable Long id,
            @RequestBody ChangeSellerDto dto
    ) {
        service.changeSeller(id, dto);
    }

    @Operation(
            summary = "Снять продавца"
    )
    @PatchMapping("{id}/remove-seller")
    public void removeSeller(
            @PathVariable Long id
    ) {
        service.removeSeller(id);
    }

}
