package ru.fujitsu.cafeteria.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ru.fujitsu.cafeteria.dto.AdminAccountRequest;
import ru.fujitsu.cafeteria.dto.CreateStaffUserDto;
import ru.fujitsu.cafeteria.dto.UserResponseDto;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.exception.DuplicateKeycloakUserException;
import ru.fujitsu.cafeteria.mapper.UserMapper;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.service.UserService;

import java.util.UUID;

@Tag(
        name = "API Админов"
)
@RestController
@RequestMapping("admin/users")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class AdminUserController {

    UserService service;
    UserMapper mapper;

    @GetMapping
    public PagedModel<UserResponseDto> list(
            @RequestParam(name = "query", required = false) String query,
            @RequestParam(name = "role", required = false) Role role,
            @RequestParam(name = "enabled", required = false) Boolean enabled,
            @PageableDefault(size = 25, sort = "username") Pageable pageable
    ) {
        return new PagedModel<>(service.search(query, role, enabled, pageable).map(mapper::toResponseDto));
    }

    @PostMapping("accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDto createAccount(@Valid @RequestBody AdminAccountRequest dto) {
        try {
            return mapper.toResponseDto(service.createAccount(dto.toKeycloakRequest()));
        } catch (DuplicateKeycloakUserException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Логин или почта уже заняты", e);
        }
    }

    @PatchMapping("{id}")
    public UserResponseDto updateAccess(
            @PathVariable("id") UUID id,
            @Valid @RequestBody AccessRequest dto,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        if (dto.role() == null && dto.enabled() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Укажите роль или статус");
        }
        return mapper.toResponseDto(service.updateAccess(id, dto.role(), dto.enabled(), actor.getId()));
    }

    public record AccessRequest(Role role, Boolean enabled) {}

    @Operation(
            summary = "Создать администратора или продавца"
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDto create(
            @Valid @RequestBody CreateStaffUserDto dto
    ) {
        return mapper.toResponseDto(service.createStaffUser(dto));
    }

}
