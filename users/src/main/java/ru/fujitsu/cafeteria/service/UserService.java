package ru.fujitsu.cafeteria.service;

import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.CreateStaffUserDto;
import ru.fujitsu.cafeteria.dto.UserCreateDto;

import java.util.Optional;
import java.util.UUID;

public interface UserService {
    Optional<User> findById(UUID id);

    User create(UserCreateDto dto);

    User createStaffUser(CreateStaffUserDto dto);
}
