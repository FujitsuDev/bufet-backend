package ru.fujitsu.cafeteria.dto.cafeteria.menuposition;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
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
public class UpdateMenuPositionDto {
    @PositiveOrZero
    Long expectedVersion;

    @PositiveOrZero
    Integer availableCount;

    @DecimalMin(value = "0", inclusive = false)
    @Digits(integer = 17, fraction = 2)
    BigDecimal pricePerUnit;
}
