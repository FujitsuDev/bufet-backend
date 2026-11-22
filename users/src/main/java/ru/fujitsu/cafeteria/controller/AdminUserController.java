package ru.fujitsu.cafeteria.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.dto.CreateStaffUserDto;
import ru.fujitsu.cafeteria.dto.UserResponseDto;
import ru.fujitsu.cafeteria.mapper.UserMapper;
import ru.fujitsu.cafeteria.service.UserService;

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
