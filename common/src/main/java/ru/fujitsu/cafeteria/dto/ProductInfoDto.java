package ru.fujitsu.cafeteria.dto;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductInfoDto {
    Long id;

    String name;

    String description;

    CategoryInfoDto category;
}
