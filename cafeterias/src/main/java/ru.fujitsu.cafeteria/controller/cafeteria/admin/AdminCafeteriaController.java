package ru.fujitsu.cafeteria.controller.cafeteria.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
            @Valid @RequestBody CreateCafeteriaDto dto
    ) {
        service.create(dto);
    }

    @Operation(
            summary = "Обновить буфет"
    )
    @PutMapping("{id}")
    public void update(
            @PathVariable(name = "id") Long id,
            @Valid @RequestBody UpdateCafeteriaDto dto
    ) {
        service.update(id, dto);
    }

    @Operation(
            summary = "Удалить буфет"
    )
    @DeleteMapping("{id}")
    public void delete(
            @PathVariable(name = "id") Long id
    ) {
        service.deleteById(id);
    }

    @Operation(
            summary = "Деактивировать буфет"
    )
    @PatchMapping("{id}")
    public void deactivate(
            @PathVariable(name = "id") Long id
    ) {
        service.deactivate(id);
    }

    @Operation(
            summary = "Сменить продавца"
    )
    @PatchMapping("{id}/change-seller")
    public void changeSeller(
            @PathVariable(name = "id") Long id,
            @Valid @RequestBody ChangeSellerDto dto
    ) {
        service.changeSeller(id, dto);
    }

    @Operation(
            summary = "Снять продавца"
    )
    @PatchMapping("{id}/remove-seller")
    public void removeSeller(
            @PathVariable(name = "id") Long id
    ) {
        service.removeSeller(id);
    }

}
