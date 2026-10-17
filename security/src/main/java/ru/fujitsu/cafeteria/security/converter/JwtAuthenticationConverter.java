package ru.fujitsu.cafeteria.security.converter;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.UserCreateDto;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.service.UserService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Component
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    UserService userService;

    @Override
    public AbstractAuthenticationToken convert(Jwt source) {
        UUID keyCloakId = UUID.fromString(Objects.requireNonNull(source.getSubject()));
        String username = source.getClaimAsString("preferred_username");
        String firstName = source.getClaimAsString("given_name");
        String lastName = source.getClaimAsString("family_name");
        String email = source.getClaimAsString("email");
        Role role = Role.valueOf(source.getClaimAsString("role"));
        Long cafeteriaId = Optional.ofNullable(source.getClaimAsString("cafeteria_id"))
                .map(Long::valueOf)
                .orElse(null);

        User user = userService.findByKeycloakId(keyCloakId)
                .orElseGet(() -> userService.create(
                        UserCreateDto.builder()
                                .keycloakId(keyCloakId)
                                .email(email)
                                .firstName(firstName)
                                .lastName(lastName)
                                .role(role)
                                .username(username)
                                .build()
                        )
                );

        UserPrincipal principal = UserPrincipal.builder()
                .userId(user.getId())
                .keyCloakId(keyCloakId)
                .cafeteriaId(cafeteriaId)
                .username(username)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .role(role)
                .build();

        return new JwtAuthenticationToken(
                source,
                principal,
                List.of(new SimpleGrantedAuthority(role.name()))
        );
    }
}
