package ru.fujitsu.cafeteria.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import ru.fujitsu.cafeteria.client.KeycloakClient;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.db.repository.UserRepository;
import ru.fujitsu.cafeteria.dto.CreateStaffUserDto;
import ru.fujitsu.cafeteria.dto.UserCreateDto;
import ru.fujitsu.cafeteria.dto.keycloak.KeycloakUserCreateDto;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.exception.InvalidStaffUserException;
import ru.fujitsu.cafeteria.mapper.UserMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    UserRepository repository;

    @Mock
    UserMapper mapper;

    @Mock
    KeycloakClient keycloakClient;

    @InjectMocks
    UserServiceImpl service;

    @Test
    void createStaffUserShouldCreateUserInKeycloakAndDatabase() {
        UUID keycloakId = UUID.randomUUID();
        User user = new User();
        when(keycloakClient.createUser(any())).thenReturn(keycloakId);
        when(mapper.create(any(UserCreateDto.class))).thenReturn(user);
        when(repository.saveAndFlush(user)).thenReturn(user);

        User createdUser = service.createStaffUser(staffDto(Role.SELLER));

        assertThat(createdUser).isSameAs(user);

        ArgumentCaptor<KeycloakUserCreateDto> keycloakCaptor = ArgumentCaptor.forClass(KeycloakUserCreateDto.class);
        verify(keycloakClient).createUser(keycloakCaptor.capture());

        KeycloakUserCreateDto keycloakUser = keycloakCaptor.getValue();
        assertThat(keycloakUser.getUsername()).isEqualTo("seller");
        assertThat(keycloakUser.getEmail()).isEqualTo("seller@example.com");
        assertThat(keycloakUser.getFirstName()).isEqualTo("John");
        assertThat(keycloakUser.getLastName()).isEqualTo("Doe");
        assertThat(keycloakUser.getPassword()).isEqualTo("secret");
        assertThat(keycloakUser.getRole()).isEqualTo(Role.SELLER);

        ArgumentCaptor<UserCreateDto> databaseCaptor = ArgumentCaptor.forClass(UserCreateDto.class);
        verify(mapper).create(databaseCaptor.capture());

        UserCreateDto databaseUser = databaseCaptor.getValue();
        assertThat(databaseUser.getId()).isEqualTo(keycloakId);
        assertThat(databaseUser.getUsername()).isEqualTo("seller");
        assertThat(databaseUser.getRole()).isEqualTo(Role.SELLER);

        verify(repository).saveAndFlush(user);
    }

    @Test
    void createStaffUserShouldCreateAdministrator() {
        UUID keycloakId = UUID.randomUUID();
        when(keycloakClient.createUser(any())).thenReturn(keycloakId);
        when(mapper.create(any(UserCreateDto.class))).thenReturn(new User());
        when(repository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.createStaffUser(staffDto(Role.ADMIN));

        ArgumentCaptor<KeycloakUserCreateDto> keycloakCaptor = ArgumentCaptor.forClass(KeycloakUserCreateDto.class);
        verify(keycloakClient).createUser(keycloakCaptor.capture());

        assertThat(keycloakCaptor.getValue().getRole()).isEqualTo(Role.ADMIN);

        ArgumentCaptor<UserCreateDto> databaseCaptor = ArgumentCaptor.forClass(UserCreateDto.class);
        verify(mapper).create(databaseCaptor.capture());

        assertThat(databaseCaptor.getValue().getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void createStaffUserShouldRejectClientRole() {
        assertThatThrownBy(() -> service.createStaffUser(staffDto(Role.CLIENT)))
                .isInstanceOf(InvalidStaffUserException.class);

        verifyNoInteractions(keycloakClient, mapper, repository);
    }

    @Test
    void createStaffUserShouldRejectMissingRole() {
        assertThatThrownBy(() -> service.createStaffUser(staffDto(null)))
                .isInstanceOf(InvalidStaffUserException.class);

        verifyNoInteractions(keycloakClient, mapper, repository);
    }

    @Test
    void createStaffUserShouldRejectBlankPassword() {
        CreateStaffUserDto dto = staffDto(Role.SELLER);
        dto.setPassword(" ");

        assertThatThrownBy(() -> service.createStaffUser(dto))
                .isInstanceOf(InvalidStaffUserException.class);

        verifyNoInteractions(keycloakClient, mapper, repository);
    }

    @Test
    void createStaffUserShouldRejectMissingRequiredFields() {
        CreateStaffUserDto dto = staffDto(Role.SELLER);
        dto.setLastName(null);

        assertThatThrownBy(() -> service.createStaffUser(dto))
                .isInstanceOf(InvalidStaffUserException.class);

        verifyNoInteractions(keycloakClient, mapper, repository);
    }

    @Test
    void createStaffUserShouldDeleteKeycloakUserWhenDatabaseSaveFails() {
        UUID keycloakId = UUID.randomUUID();
        User user = new User();
        when(keycloakClient.createUser(any())).thenReturn(keycloakId);
        when(mapper.create(any(UserCreateDto.class))).thenReturn(user);
        when(repository.saveAndFlush(user)).thenThrow(new DataIntegrityViolationException("duplicate username"));

        assertThatThrownBy(() -> service.createStaffUser(staffDto(Role.SELLER)))
                .isInstanceOf(DataIntegrityViolationException.class);

        verify(keycloakClient).deleteUser(keycloakId);
    }

    private CreateStaffUserDto staffDto(Role role) {
        return CreateStaffUserDto.builder()
                .username("seller")
                .email("seller@example.com")
                .firstName("John")
                .lastName("Doe")
                .password("secret")
                .role(role)
                .build();
    }

}
