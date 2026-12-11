package ru.fujitsu.cafeteria.dto.cafeteria.menuposition;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import ru.fujitsu.cafeteria.dto.product.ProductCardDto;

import java.math.BigDecimal;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MenuPositionCardDto {
    Long id;

    ProductCardDto product;

    Integer availableCount;

    Long version;

    BigDecimal pricePerUnit;
}
