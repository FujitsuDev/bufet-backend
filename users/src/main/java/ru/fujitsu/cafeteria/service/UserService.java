package ru.fujitsu.cafeteria.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.CreateStaffUserDto;
import ru.fujitsu.cafeteria.dto.UserCreateDto;
import ru.fujitsu.cafeteria.dto.keycloak.KeycloakUserCreateDto;
import ru.fujitsu.cafeteria.enumiration.Role;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserService {
    Optional<User> findById(UUID id);

    List<User> findByIds(Iterable<UUID> ids);

    Optional<User> lockAccount(UUID id);

    User create(UserCreateDto dto);

    User registerClient(KeycloakUserCreateDto dto);

    User createStaffUser(CreateStaffUserDto dto);

    User createAccount(KeycloakUserCreateDto dto);

    Page<User> search(String query, Role role, Boolean enabled, Pageable pageable);

    User updateAccess(UUID id, Role role, Boolean enabled, UUID actorId);
}
