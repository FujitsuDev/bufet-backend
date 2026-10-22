package ru.fujitsu.cafeteria.dto.product;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import ru.fujitsu.cafeteria.db.Category;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateProductDto {

    Long categoryId;

    String name;

    String pictureUrl;

    String description;

}
