package ru.fujitsu.cafeteria.dto;

import lombok.*;
import lombok.experimental.FieldDefaults;
import ru.fujitsu.cafeteria.enumiration.Role;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserResponseDto {

    UUID id;

    String username;

    String email;

    String firstName;

    String lastName;

    Role role;

    boolean enabled;

}
