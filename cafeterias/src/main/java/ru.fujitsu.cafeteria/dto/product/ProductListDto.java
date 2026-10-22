package ru.fujitsu.cafeteria.dto.product;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductListDto {

    Long id;

    String categoryTitle;

    String name;

    String pictureUrl;

    String description;

}
