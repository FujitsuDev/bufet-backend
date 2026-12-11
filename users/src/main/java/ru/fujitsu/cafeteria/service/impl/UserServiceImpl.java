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
import ru.fujitsu.cafeteria.mapper.UserMapper;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.service.UserService;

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

    private User createAccount(KeycloakUserCreateDto dto) {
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

    private void deleteKeycloakUser(UUID id) {
        try {
            keycloakClient.deleteUser(id);
        } catch (RuntimeException e) {
            log.error("Failed to roll back Keycloak user {} after database error", id, e);
        }
    }
}
