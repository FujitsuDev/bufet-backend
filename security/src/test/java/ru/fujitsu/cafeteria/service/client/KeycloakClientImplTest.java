package ru.fujitsu.cafeteria.service.client;

import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.mockito.ArgumentCaptor;
import ru.fujitsu.cafeteria.dto.keycloak.KeycloakUserCreateDto;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.exception.KeycloakClientException;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KeycloakClientImplTest {

    static final String REALM = "cafeteria-realm";

    UsersResource usersResource;

    KeycloakClientImpl client;

    @BeforeEach
    void setUp() {
        Keycloak keycloak = mock(Keycloak.class);
        RealmResource realmResource = mock(RealmResource.class);
        usersResource = mock(UsersResource.class);

        when(keycloak.realm(REALM)).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);

        client = new KeycloakClientImpl(keycloak, REALM);
    }

    @Test
    void createUserShouldCreateUserInKeycloakAndReturnCreatedId() {
        UUID userId = UUID.randomUUID();
        Response response = createdResponse(userId);
        when(usersResource.create(any())).thenReturn(response);

        UUID createdId = client.createUser(staffDto());

        assertThat(createdId).isEqualTo(userId);

        ArgumentCaptor<UserRepresentation> representationCaptor = ArgumentCaptor.forClass(UserRepresentation.class);
        verify(usersResource).create(representationCaptor.capture());

        UserRepresentation representation = representationCaptor.getValue();

        assertThat(representation.getUsername()).isEqualTo("seller");
        assertThat(representation.getEmail()).isEqualTo("seller@example.com");
        assertThat(representation.getFirstName()).isEqualTo("John");
        assertThat(representation.getLastName()).isEqualTo("Doe");
        assertThat(representation.isEnabled()).isTrue();
        assertThat(representation.getAttributes()).containsEntry("role", List.of(Role.SELLER.name()));

        assertThat(representation.getCredentials())
                .singleElement()
                .satisfies(credential -> {
                    assertThat(credential.getType()).isEqualTo(CredentialRepresentation.PASSWORD);
                    assertThat(credential.getValue()).isEqualTo("secret");
                    assertThat(credential.isTemporary()).isFalse();
                });
    }

    @Test
    void createUserShouldThrowExceptionWhenKeycloakRejectsUser() {
        Response response = mock(Response.class);
        when(response.getStatus()).thenReturn(Response.Status.CONFLICT.getStatusCode());
        when(usersResource.create(any())).thenReturn(response);

        assertThatThrownBy(() -> client.createUser(staffDto()))
                .isInstanceOf(KeycloakClientException.class)
                .hasMessageContaining("seller");
    }

    @Test
    void deleteUserShouldRemoveUserFromKeycloak() {
        UUID userId = UUID.randomUUID();
        UserResource userResource = mock(UserResource.class);
        when(usersResource.get(userId.toString())).thenReturn(userResource);

        client.deleteUser(userId);

        verify(userResource).remove();
    }

    @Test
    void deleteUserShouldIgnoreMissingUser() {
        UUID userId = UUID.randomUUID();
        UserResource userResource = mock(UserResource.class);
        when(usersResource.get(userId.toString())).thenReturn(userResource);
        doThrow(new NotFoundException()).when(userResource).remove();

        assertThatCode(() -> client.deleteUser(userId)).doesNotThrowAnyException();
    }

    @Test
    void setUserCafeteriaIdShouldUpdateAttributeAndKeepOtherAttributes() {
        UUID userId = UUID.randomUUID();
        UserResource userResource = mock(UserResource.class);
        when(usersResource.get(userId.toString())).thenReturn(userResource);

        UserRepresentation representation = new UserRepresentation();
        representation.setAttributes(new HashMap<>(Map.of("role", List.of(Role.SELLER.name()))));
        when(userResource.toRepresentation()).thenReturn(representation);

        client.setUserCafeteriaId(userId, 42L);

        ArgumentCaptor<UserRepresentation> representationCaptor = ArgumentCaptor.forClass(UserRepresentation.class);
        verify(userResource).update(representationCaptor.capture());

        assertThat(representationCaptor.getValue().getAttributes())
                .containsEntry("cafeteria_id", List.of("42"))
                .containsEntry("role", List.of(Role.SELLER.name()));
    }

    @Test
    void setUserCafeteriaIdShouldRemoveAttributeWhenCafeteriaIdIsNull() {
        UUID userId = UUID.randomUUID();
        UserResource userResource = mock(UserResource.class);
        when(usersResource.get(userId.toString())).thenReturn(userResource);

        UserRepresentation representation = new UserRepresentation();
        representation.setAttributes(new HashMap<>(Map.of(
                "role", List.of(Role.SELLER.name()),
                "cafeteria_id", List.of("42")
        )));
        when(userResource.toRepresentation()).thenReturn(representation);

        client.setUserCafeteriaId(userId, null);

        ArgumentCaptor<UserRepresentation> representationCaptor = ArgumentCaptor.forClass(UserRepresentation.class);
        verify(userResource).update(representationCaptor.capture());

        assertThat(representationCaptor.getValue().getAttributes())
                .doesNotContainKey("cafeteria_id")
                .containsEntry("role", List.of(Role.SELLER.name()));
    }

    @Test
    void setUserCafeteriaIdShouldThrowExceptionWhenUserIsMissing() {
        UUID userId = UUID.randomUUID();
        UserResource userResource = mock(UserResource.class);
        when(usersResource.get(userId.toString())).thenReturn(userResource);
        when(userResource.toRepresentation()).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> client.setUserCafeteriaId(userId, 42L))
                .isInstanceOf(KeycloakClientException.class);
    }

    @Test
    void setUserCafeteriaIdShouldIgnoreMissingUserWhenCafeteriaIdIsNull() {
        UUID userId = UUID.randomUUID();
        UserResource userResource = mock(UserResource.class);
        when(usersResource.get(userId.toString())).thenReturn(userResource);
        when(userResource.toRepresentation()).thenThrow(new NotFoundException());

        assertThatCode(() -> client.setUserCafeteriaId(userId, null)).doesNotThrowAnyException();
        verify(userResource, never()).update(any());
    }

    private Response createdResponse(UUID userId) {
        Response response = mock(Response.class);
        when(response.getStatus()).thenReturn(Response.Status.CREATED.getStatusCode());
        when(response.getStatusInfo()).thenReturn(Response.Status.CREATED);
        when(response.getLocation()).thenReturn(
                URI.create("http://keycloak/admin/realms/%s/users/%s".formatted(REALM, userId))
        );
        return response;
    }

    private KeycloakUserCreateDto staffDto() {
        return KeycloakUserCreateDto.builder()
                .username("seller")
                .email("seller@example.com")
                .firstName("John")
                .lastName("Doe")
                .password("secret")
                .role(Role.SELLER)
                .build();
    }

}
