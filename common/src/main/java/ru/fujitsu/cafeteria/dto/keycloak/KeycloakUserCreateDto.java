package ru.fujitsu.cafeteria.dto.keycloak;

import lombok.*;
import lombok.experimental.FieldDefaults;
import ru.fujitsu.cafeteria.enumiration.Role;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class KeycloakUserCreateDto {

    String username;

    String email;

    String firstName;

    String lastName;

    String password;

    Role role;

}
