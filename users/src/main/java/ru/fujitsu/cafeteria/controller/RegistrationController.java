package ru.fujitsu.cafeteria.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.fujitsu.cafeteria.dto.keycloak.KeycloakUserCreateDto;
import ru.fujitsu.cafeteria.service.UserService;
import ru.fujitsu.cafeteria.exception.DuplicateKeycloakUserException;

@RestController
@RequiredArgsConstructor
public class RegistrationController {
    private final UserService users;

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody Registration request) {
        try {
            users.registerClient(KeycloakUserCreateDto.builder()
                    .username(request.username().strip())
                    .email(request.email().strip())
                    .firstName(request.firstName().strip())
                    .lastName(request.lastName().strip())
                    .password(request.password())
                    .build());
        } catch (DuplicateKeycloakUserException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username or email is already in use", exception);
        }
    }

    public record Registration(
            @NotBlank @Size(max = 255) String username,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 255) String firstName,
            @NotBlank @Size(max = 255) String lastName,
            @NotBlank @Size(max = 128) String password
    ) {}
}
