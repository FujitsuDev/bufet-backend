package ru.fujitsu.cafeteria.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import java.util.stream.Stream;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import static org.mockito.Mockito.verifyNoInteractions;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminUserControllerTest {

    UserService service = mock(UserService.class);
    UserMapper mapper = mock(UserMapper.class);
    MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new AdminUserController(service, mapper))
            .setValidator(validator())
            .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
            .build();

    private static LocalValidatorFactoryBean validator() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        return validator;
    }

    @Test
    void listBindsSearchFiltersAndPagination() throws Exception {
        var pageable = PageRequest.of(1, 25, Sort.by("username"));
        when(service.search("Иван", Role.CLIENT, false, pageable)).thenReturn(Page.empty(pageable));

        mockMvc.perform(get("/admin/users")
                        .param("query", "Иван")
                        .param("role", "CLIENT")
                        .param("enabled", "false")
                        .param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page.number").value(1));
    }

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


    @ParameterizedTest
    @MethodSource("invalidRequests")
    void createShouldRejectInvalidRequestBeforeCallingService(String request) throws Exception {
        mockMvc.perform(post("/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service, mapper);
    }

    static Stream<String> invalidRequests() {
        String valid = """
                {"username":"seller","email":"seller@example.com","firstName":"John",
                 "lastName":"Doe","password":"secret","role":"SELLER"}
                """;
        Stream<String> invalidFields = Stream.of(
                "\"username\":\"seller\"", "\"email\":\"seller@example.com\"",
                "\"firstName\":\"John\"", "\"lastName\":\"Doe\"", "\"password\":\"secret\"")
                .flatMap(field -> Stream.of(valid.replace(field, field.split(":")[0] + ":null"),
                        valid.replace(field, field.split(":")[0] + ":\" \"")));
        return Stream.concat(invalidFields, Stream.of(
                valid.replace("\"SELLER\"", "\"CLIENT\""),
                valid.replace("\"SELLER\"", "null")));
    }
}
