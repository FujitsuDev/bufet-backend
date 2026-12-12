package ru.fujitsu.cafeteria.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.fujitsu.cafeteria.client.KeycloakClient;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.db.repository.UserRepository;
import ru.fujitsu.cafeteria.dto.CreateStaffUserDto;
import ru.fujitsu.cafeteria.dto.UserCreateDto;
import ru.fujitsu.cafeteria.dto.keycloak.KeycloakUserCreateDto;
import ru.fujitsu.cafeteria.mapper.UserMapper;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.service.UserService;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@Transactional
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {


    UserRepository repository;
    UserMapper mapper;
    KeycloakClient keycloakClient;

    @Override
    public Optional<User> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findByIds(Iterable<UUID> ids) {
        return repository.findAllById(ids);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<User> lockAccount(UUID id) {
        return repository.lockById(id);
    }

    @Override
    public User create(UserCreateDto dto) {
        return repository.save(mapper.create(dto));
    }

    @Override
    public User createStaffUser(CreateStaffUserDto dto) {
        return createAccount(KeycloakUserCreateDto.builder()
                .username(dto.getUsername())
                .email(dto.getEmail())
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .password(dto.getPassword())
                .role(dto.getRole())
                .build());
    }

    @Override
    public User registerClient(KeycloakUserCreateDto dto) {
        dto.setRole(Role.CLIENT);
        return createAccount(dto);
    }

    @Override
    public User createAccount(KeycloakUserCreateDto dto) {
        UUID id = keycloakClient.createUser(dto);
        try {
            User user = mapper.create(
                    UserCreateDto.builder()
                            .id(id)
                            .username(dto.getUsername())
                            .email(dto.getEmail())
                            .firstName(dto.getFirstName())
                            .lastName(dto.getLastName())
                            .role(dto.getRole())
                            .build()
            );

            return repository.saveAndFlush(user);
        } catch (RuntimeException e) {
            deleteKeycloakUser(id);
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<User> search(String query, Role role, Boolean enabled, Pageable pageable) {
        Specification<User> filters = Specification.unrestricted();
        if (query != null && !query.isBlank()) {
            String escaped = query.strip().toLowerCase(Locale.ROOT)
                    .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
            String pattern = "%" + escaped + "%";
            filters = filters.and((user, ignored, builder) -> {
                var firstName = user.<String>get("firstName");
                var lastName = user.<String>get("lastName");
                return builder.or(
                        builder.like(builder.lower(user.get("username")), pattern, '\\'),
                        builder.like(builder.lower(user.get("email")), pattern, '\\'),
                        builder.like(builder.lower(builder.concat(builder.concat(firstName, " "), lastName)), pattern, '\\'),
                        builder.like(builder.lower(builder.concat(builder.concat(lastName, " "), firstName)), pattern, '\\')
                );
            });
        }
        if (role != null) {
            filters = filters.and((user, ignored, builder) -> builder.equal(user.get("role"), role));
        }
        if (enabled != null) {
            filters = filters.and((user, ignored, builder) -> builder.equal(user.get("enabled"), enabled));
        }
        return repository.findAll(filters, pageable);
    }

    @Override
    public User updateAccess(UUID id, Role role, Boolean enabled, UUID actorId) {
        if (id.equals(actorId) && (Boolean.FALSE.equals(enabled) || (role != null && role != Role.ADMIN))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Нельзя изменить доступ своего аккаунта");
        }
        User user = repository.lockById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
        Role nextRole = role == null ? user.getRole() : role;
        boolean nextEnabled = enabled == null ? user.isEnabled() : enabled;
        if (user.getRole() == nextRole && user.isEnabled() == nextEnabled) {
            return user;
        }
        user.setRole(nextRole);
        user.setEnabled(nextEnabled);
        user.setSessionInvalidatedAt(Instant.now());
        repository.flush();
        keycloakClient.updateAccount(id, nextRole, nextEnabled);
        return user;
    }

    private void deleteKeycloakUser(UUID id) {
        try {
            keycloakClient.deleteUser(id);
        } catch (RuntimeException e) {
            log.error("Failed to roll back Keycloak user {} after database error", id, e);
        }
    }
}
