package ru.fujitsu.cafeteria.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.client.KeycloakClient;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.db.repository.UserRepository;
import ru.fujitsu.cafeteria.dto.CreateStaffUserDto;
import ru.fujitsu.cafeteria.dto.UserCreateDto;
import ru.fujitsu.cafeteria.dto.keycloak.KeycloakUserCreateDto;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.exception.InvalidStaffUserException;
import ru.fujitsu.cafeteria.mapper.UserMapper;
import ru.fujitsu.cafeteria.service.UserService;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

@Slf4j
@Service
@Transactional
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    static final Set<Role> STAFF_ROLES = EnumSet.of(Role.ADMIN, Role.SELLER);

    UserRepository repository;
    UserMapper mapper;
    KeycloakClient keycloakClient;

    @Override
    public Optional<User> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public User create(UserCreateDto dto) {
        return repository.save(mapper.create(dto));
    }

    @Override
    public User createStaffUser(CreateStaffUserDto dto) {
        validate(dto);

        UUID id = keycloakClient.createUser(
                KeycloakUserCreateDto.builder()
                        .username(dto.getUsername())
                        .email(dto.getEmail())
                        .firstName(dto.getFirstName())
                        .lastName(dto.getLastName())
                        .password(dto.getPassword())
                        .role(dto.getRole())
                        .build()
        );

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

    private void validate(CreateStaffUserDto dto) {
        if (!STAFF_ROLES.contains(dto.getRole())) {
            throw new InvalidStaffUserException(
                    "Administrator can create only ADMIN or SELLER users, but got: " + dto.getRole()
            );
        }

        if (Stream.of(dto.getUsername(), dto.getEmail(), dto.getFirstName(), dto.getLastName(), dto.getPassword())
                .anyMatch(value -> value == null || value.isBlank())) {
            throw new InvalidStaffUserException(
                    "Username, email, first name, last name and password are required"
            );
        }
    }

    private void deleteKeycloakUser(UUID id) {
        try {
            keycloakClient.deleteUser(id);
        } catch (RuntimeException e) {
            log.error("Failed to roll back Keycloak user {} after database error", id, e);
        }
    }
}
