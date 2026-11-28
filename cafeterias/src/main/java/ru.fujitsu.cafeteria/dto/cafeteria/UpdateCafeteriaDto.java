package ru.fujitsu.cafeteria.dto.cafeteria;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UpdateCafeteriaDto {

    @NotBlank
    @Size(max = 255)
    String title;

    @NotBlank
    @Size(max = 255)
    String address;

}
