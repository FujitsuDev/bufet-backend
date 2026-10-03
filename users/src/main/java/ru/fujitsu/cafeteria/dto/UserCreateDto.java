package ru.fujitsu.cafeteria.dto;

import lombok.*;
import lombok.experimental.FieldDefaults;
import ru.fujitsu.cafeteria.enumiration.Role;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
@Builder
public class UserCreateDto {
    UUID keycloakId;

    String username;

    String email;

    String firstName;

    String lastName;

    Role role;
}
