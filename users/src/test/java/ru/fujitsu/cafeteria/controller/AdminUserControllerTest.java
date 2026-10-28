package ru.fujitsu.cafeteria.controller;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.CreateStaffUserDto;
import ru.fujitsu.cafeteria.dto.UserResponseDto;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.mapper.UserMapper;
import ru.fujitsu.cafeteria.service.UserService;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminUserControllerTest {

    UserService service = mock(UserService.class);
    UserMapper mapper = mock(UserMapper.class);
    MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new AdminUserController(service, mapper))
            .build();

    @Test
    void createShouldCreateStaffUserAndReturnCreatedUser() throws Exception {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        when(service.createStaffUser(any())).thenReturn(user);
        when(mapper.toResponseDto(user)).thenReturn(
                UserResponseDto.builder()
                        .id(userId)
                        .username("seller")
                        .email("seller@example.com")
                        .firstName("John")
                        .lastName("Doe")
                        .role(Role.SELLER)
                        .build()
        );

        mockMvc.perform(post("/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "seller",
                                  "email": "seller@example.com",
                                  "firstName": "John",
                                  "lastName": "Doe",
                                  "password": "secret",
                                  "role": "SELLER"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.username").value("seller"))
                .andExpect(jsonPath("$.role").value("SELLER"));

        ArgumentCaptor<CreateStaffUserDto> dtoCaptor = ArgumentCaptor.forClass(CreateStaffUserDto.class);
        verify(service).createStaffUser(dtoCaptor.capture());
        assertThat(dtoCaptor.getValue().getRole()).isEqualTo(Role.SELLER);
        assertThat(dtoCaptor.getValue().getPassword()).isEqualTo("secret");
    }

}
