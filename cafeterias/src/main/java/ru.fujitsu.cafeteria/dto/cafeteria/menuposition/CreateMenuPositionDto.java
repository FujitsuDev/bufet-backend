package ru.fujitsu.cafeteria.dto.cafeteria.menuposition;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateMenuPositionDto {
    Long productId;

    Long cafeteriaId;

    Integer availableCount;

    BigDecimal pricePerUnit;
}
