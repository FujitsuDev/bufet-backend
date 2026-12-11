package ru.fujitsu.cafeteria.service;

import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.CreateStaffUserDto;
import ru.fujitsu.cafeteria.dto.UserCreateDto;
import ru.fujitsu.cafeteria.dto.keycloak.KeycloakUserCreateDto;

import java.util.Optional;
import java.util.UUID;

public interface UserService {
    Optional<User> findById(UUID id);

    User create(UserCreateDto dto);

    User registerClient(KeycloakUserCreateDto dto);

    User createStaffUser(CreateStaffUserDto dto);
}
