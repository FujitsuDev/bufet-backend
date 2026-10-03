package ru.fujitsu.cafeteria.service;

import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.UserCreateDto;

import java.util.Optional;
import java.util.UUID;

public interface UserService {
    Optional<User> findByKeycloakId(UUID keycloakId);

    User create(UserCreateDto dto);
}
