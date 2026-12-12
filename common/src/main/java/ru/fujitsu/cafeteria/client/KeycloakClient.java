package ru.fujitsu.cafeteria.client;

import ru.fujitsu.cafeteria.dto.keycloak.KeycloakUserCreateDto;
import ru.fujitsu.cafeteria.enumiration.Role;

import java.util.UUID;

public interface KeycloakClient {

    /**
     * Создаёт пользователя в Keycloak и возвращает его идентификатор.
     */
    UUID createUser(KeycloakUserCreateDto dto);

    /**
     * Удаляет пользователя из Keycloak. Отсутствующий пользователь не считается ошибкой.
     */
    void deleteUser(UUID userId);

    void updateAccount(UUID userId, Role role, boolean enabled);

    /**
     * Устанавливает пользователю атрибут с идентификатором буфета.
     * Значение {@code null} удаляет атрибут.
     */
    void setUserCafeteriaId(UUID userId, Long cafeteriaId);

}
