package ru.fujitsu.cafeteria.dto.product;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties("pictureUrl")
public record MultipartProductDto(
        @NotNull @Positive Long categoryId,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 255) String description
) {}
