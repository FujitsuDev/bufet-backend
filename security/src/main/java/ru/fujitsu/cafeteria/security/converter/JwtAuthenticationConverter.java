package ru.fujitsu.cafeteria.security.converter;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.UserCreateDto;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.service.UserService;
import ru.fujitsu.cafeteria.util.JwtTokenClaimsUtils;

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
        UUID id = UUID.fromString(Objects.requireNonNull(source.getSubject()));
        String username = source.getClaimAsString(JwtTokenClaimsUtils.USERNAME_CLAIM_NAME);
        String firstName = source.getClaimAsString(JwtTokenClaimsUtils.FIRSTNAME_CLAIM_NAME);
        String lastName = source.getClaimAsString(JwtTokenClaimsUtils.LASTNAME_CLAIM_NAME);
        String email = source.getClaimAsString(JwtTokenClaimsUtils.EMAIL_CLAIM_NAME);
        Role role = Role.valueOf(source.getClaimAsString(JwtTokenClaimsUtils.ROLE_CLAIM_NAME));
        Long cafeteriaId = Optional.ofNullable(source.getClaimAsString(JwtTokenClaimsUtils.CAFETERIA_ID_CLAIM_NAME))
                .map(Long::valueOf)
                .orElse(null);

        User user = userService.findById(id)
                .orElseGet(() -> userService.create(
                        UserCreateDto.builder()
                                .id(id)
                                .email(email)
                                .firstName(firstName)
                                .lastName(lastName)
                                .role(role)
                                .username(username)
                                .build()
                        )
                );

        var invalidatedAt = user.getSessionInvalidatedAt();
        if (!user.isEnabled()
                || (user.getRole() != null && user.getRole() != role)
                || (invalidatedAt != null && (source.getIssuedAt() == null || source.getIssuedAt().isBefore(invalidatedAt)))) {
            throw new InvalidBearerTokenException("User access has changed");
        }

        UserPrincipal principal = UserPrincipal.builder()
                .id(id)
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
