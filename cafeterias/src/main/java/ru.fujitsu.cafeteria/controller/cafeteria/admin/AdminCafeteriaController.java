package ru.fujitsu.cafeteria.controller.cafeteria.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.cafeteria.AdminCafeteriaDto;
import ru.fujitsu.cafeteria.dto.cafeteria.ChangeSellerDto;
import ru.fujitsu.cafeteria.dto.cafeteria.CreateCafeteriaDto;
import ru.fujitsu.cafeteria.dto.cafeteria.UpdateCafeteriaDto;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.service.CafeteriaService;
import ru.fujitsu.cafeteria.service.UserService;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Tag(
        name = "API Админов"
)
@RestController
@RequestMapping("admin/cafeterias")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class AdminCafeteriaController {

    CafeteriaService service;
    UserService users;

    @Operation(summary = "Получить все буфеты и их продавцов")
    @GetMapping
    public List<AdminCafeteriaDto> list() {
        var cafeterias = service.findAllForAdmin();
        var sellerIds = cafeterias.stream().flatMap(cafeteria -> cafeteria.getSellerIds().stream()).distinct().toList();
        var sellers = users.findByIds(sellerIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return cafeterias.stream().map(cafeteria -> {
            var assigned = cafeteria.getSellerIds().stream().sorted()
                    .map(id -> seller(id, sellers.get(id))).toList();
            return new AdminCafeteriaDto(cafeteria.getId(), cafeteria.getTitle(), cafeteria.getAddress(),
                    cafeteria.isActive(), assigned);
        }).toList();
    }

    @Operation(summary = "Сохранить список назначенных продавцов")
    @PutMapping("{id}/sellers")
    public void replaceSellers(
            @PathVariable(name = "id") Long id,
            @Valid @RequestBody SellerSelection dto
    ) {
        service.replaceSellers(id, dto.sellerIds());
    }

    public record SellerSelection(@NotNull Set<@NotNull UUID> sellerIds) {}

    private AdminCafeteriaDto.Seller seller(UUID id, User user) {
        if (user == null) {
            return new AdminCafeteriaDto.Seller(id, null, null, null, false);
        }
        return new AdminCafeteriaDto.Seller(id, user.getUsername(), user.getFirstName(), user.getLastName(),
                user.isEnabled() && user.getRole() == Role.SELLER);
    }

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
