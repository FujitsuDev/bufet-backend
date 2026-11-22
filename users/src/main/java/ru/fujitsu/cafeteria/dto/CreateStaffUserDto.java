package ru.fujitsu.cafeteria.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.AssertTrue;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import lombok.experimental.FieldDefaults;
import ru.fujitsu.cafeteria.enumiration.Role;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateStaffUserDto {

    @NotBlank
    String username;

    @NotBlank
    String email;

    @NotBlank
    String firstName;

    @NotBlank
    String lastName;

    @NotBlank
    String password;

    @NotNull
    Role role;

    @AssertTrue(message = "Only ADMIN or SELLER roles are allowed")
    @JsonIgnore
    public boolean isStaffRole() {
        return role == null || role == Role.ADMIN || role == Role.SELLER;
    }

}
