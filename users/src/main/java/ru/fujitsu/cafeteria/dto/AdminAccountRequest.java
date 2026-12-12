package ru.fujitsu.cafeteria.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.fujitsu.cafeteria.dto.keycloak.KeycloakUserCreateDto;
import ru.fujitsu.cafeteria.enumiration.Role;

public record AdminAccountRequest(
        @NotBlank @Size(max = 255) String username,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 255) String firstName,
        @NotBlank @Size(max = 255) String lastName,
        @NotBlank @Size(max = 255) String password,
        @NotNull Role role
) {
    public KeycloakUserCreateDto toKeycloakRequest() {
        return KeycloakUserCreateDto.builder()
                .username(username.strip())
                .email(email.strip())
                .firstName(firstName.strip())
                .lastName(lastName.strip())
                .password(password)
                .role(role)
                .build();
    }
}
