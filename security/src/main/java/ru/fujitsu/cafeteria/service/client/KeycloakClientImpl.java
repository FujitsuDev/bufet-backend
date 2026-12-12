package ru.fujitsu.cafeteria.service.client;

import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.CreatedResponseUtil;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ru.fujitsu.cafeteria.client.KeycloakClient;
import ru.fujitsu.cafeteria.dto.keycloak.KeycloakUserCreateDto;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.exception.KeycloakClientException;
import ru.fujitsu.cafeteria.exception.DuplicateKeycloakUserException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KeycloakClientImpl implements KeycloakClient {

    static final String CAFETERIA_ID_ATTRIBUTE = "cafeteria_id";
    static final String ROLE_ATTRIBUTE = "role";

    Keycloak keycloak;
    String realm;

    public KeycloakClientImpl(Keycloak keycloak, @Value("${keycloak.realm}") String realm) {
        this.keycloak = keycloak;
        this.realm = realm;
    }

    @Override
    public UUID createUser(KeycloakUserCreateDto dto) {
        UserRepresentation representation = new UserRepresentation();
        representation.setUsername(dto.getUsername());
        representation.setEmail(dto.getEmail());
        representation.setFirstName(dto.getFirstName());
        representation.setLastName(dto.getLastName());
        representation.setEnabled(true);
        representation.setEmailVerified(true);

        if (dto.getRole() != null) {
            representation.setAttributes(Map.of(ROLE_ATTRIBUTE, List.of(dto.getRole().name())));
        }

        if (dto.getPassword() != null) {
            CredentialRepresentation credential = new CredentialRepresentation();
            credential.setType(CredentialRepresentation.PASSWORD);
            credential.setValue(dto.getPassword());
            credential.setTemporary(false);
            representation.setCredentials(List.of(credential));
        }

        try (Response response = users().create(representation)) {
            if (response.getStatus() == Response.Status.CONFLICT.getStatusCode()) {
                throw new DuplicateKeycloakUserException(dto.getUsername());
            }
            if (response.getStatus() != Response.Status.CREATED.getStatusCode()) {
                String body = response.hasEntity() ? response.readEntity(String.class) : "";
                throw new KeycloakClientException(
                        "Failed to create user '%s' in Keycloak: status %d, body: %s"
                                .formatted(dto.getUsername(), response.getStatus(), body)
                );
            }

            String createdId = CreatedResponseUtil.getCreatedId(response);

            if (createdId == null) {
                throw new KeycloakClientException(
                        "Keycloak did not return an id for created user '%s'".formatted(dto.getUsername())
                );
            }

            return UUID.fromString(createdId);
        }
    }

    @Override
    public void deleteUser(UUID userId) {
        try {
            users().get(userId.toString()).remove();
        } catch (NotFoundException e) {
            log.warn("User {} is already absent in Keycloak", userId);
        }
    }

    @Override
    public void updateAccount(UUID userId, Role role, boolean enabled) {
        UserResource user = users().get(userId.toString());
        UserRepresentation representation = user.toRepresentation();
        Map<String, List<String>> attributes = representation.getAttributes() == null
                ? new HashMap<>()
                : new HashMap<>(representation.getAttributes());
        if (role != null) {
            attributes.put(ROLE_ATTRIBUTE, List.of(role.name()));
        }
        representation.setAttributes(attributes);
        representation.setEnabled(enabled);
        user.update(representation);
        try {
            user.logout();
        } catch (RuntimeException e) {
            log.warn("Failed to close Keycloak sessions for user {}", userId, e);
        }
    }

    @Override
    public void setUserCafeteriaId(UUID userId, Long cafeteriaId) {
        UserResource userResource = users().get(userId.toString());

        UserRepresentation userRepresentation;
        try {
            userRepresentation = userResource.toRepresentation();
        } catch (NotFoundException e) {
            if (cafeteriaId == null) {
                log.warn("User {} is absent in Keycloak, nothing to reset", userId);
                return;
            }

            throw new KeycloakClientException("User %s is not found in Keycloak".formatted(userId), e);
        }

        Map<String, List<String>> attributes = userRepresentation.getAttributes() == null
                ? new HashMap<>()
                : new HashMap<>(userRepresentation.getAttributes());

        if (cafeteriaId == null) {
            attributes.remove(CAFETERIA_ID_ATTRIBUTE);
        } else {
            attributes.put(CAFETERIA_ID_ATTRIBUTE, List.of(cafeteriaId.toString()));
        }

        userRepresentation.setAttributes(attributes);

        userResource.update(userRepresentation);
    }

    private UsersResource users() {
        return keycloak.realm(realm).users();
    }

}
