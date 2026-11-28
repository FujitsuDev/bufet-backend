package ru.fujitsu.cafeteria.dto.product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
public class UpdateProductDto {

    @NotNull
    @Positive
    Long categoryId;

    @NotBlank
    @Size(max = 255)
    String name;

    @Size(max = 255)
    String pictureUrl;

    @Size(max = 255)
    String description;

}
