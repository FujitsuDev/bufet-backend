package ru.fujitsu.cafeteria.auth;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.AuthenticatedPrincipal;
import ru.fujitsu.cafeteria.enumiration.Role;

import java.util.UUID;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@AllArgsConstructor
@Builder
public class UserPrincipal implements AuthenticatedPrincipal {
    Long userId;

    UUID keyCloakId;

    String username;

    String email;

    String firstName;

    String lastName;

    Role role;

    @Override
    public String getName() {
        return keyCloakId.toString();
    }
}
