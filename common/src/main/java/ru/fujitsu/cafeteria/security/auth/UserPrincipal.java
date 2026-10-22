package ru.fujitsu.cafeteria.security.auth;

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
    UUID id;

    Long cafeteriaId;

    String username;

    String email;

    String firstName;

    String lastName;

    Role role;

    @Override
    public String getName() {
        return id.toString();
    }

    public String getFullName() {
        return String.join(" ", firstName, lastName);
    }
}
