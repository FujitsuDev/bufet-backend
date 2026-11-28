package ru.fujitsu.cafeteria;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import ru.fujitsu.cafeteria.db.MenuPosition;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.CreateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto;
import ru.fujitsu.cafeteria.mapper.MenuPositionMapper;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MenuPositionValidationTest {
    @Test
    void validatesRequiredCreateFieldsAndOptionalUpdateFields() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var create = new CreateMenuPositionDto();
            assertThat(validator.validate(create)).extracting(v -> v.getPropertyPath().toString())
                    .contains("pricePerUnit", "productId");
            var update = new UpdateMenuPositionDto();
            assertThat(validator.validate(update)).isEmpty();
            for (String price : new String[]{"0", "-1", "1.001", "100000000000000000"}) {
                update.setPricePerUnit(new BigDecimal(price));
                assertThat(validator.validate(update)).isNotEmpty();
            }
            update.setPricePerUnit(new BigDecimal("0.01"));
            assertThat(validator.validate(update)).isEmpty();
            update.setAvailableCount(-1);
            assertThat(validator.validate(update)).isNotEmpty();
        }
    }

    @Test
    void stockOnlyUpdatePreservesPrice() {
        var position = new MenuPosition();
        position.setAvailableCount(5);
        position.setPricePerUnit(new BigDecimal("10.00"));
        var request = new UpdateMenuPositionDto();
        request.setAvailableCount(3);
        Mappers.getMapper(MenuPositionMapper.class).update(position, request);
        assertThat(position.getAvailableCount()).isEqualTo(3);
        assertThat(position.getPricePerUnit()).isEqualByComparingTo("10.00");
    }
}
