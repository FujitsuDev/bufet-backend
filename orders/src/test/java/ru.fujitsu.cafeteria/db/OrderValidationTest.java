package ru.fujitsu.cafeteria.db;

import org.junit.jupiter.api.Test;
import ru.fujitsu.cafeteria.exception.OrderRequestException;
import java.math.BigDecimal;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderValidationTest {
    @Test
    void rejectsEmptyOrderComposition() {
        assertThatThrownBy(() -> Order.validateItems(List.of())).isInstanceOf(OrderRequestException.class);
    }

    @Test
    void rejectsInvalidPriceBeforeCalculatingTotals() {
        for (String price : new String[]{"-1", "0", "0.001", "100000000000000000"}) {
            var item = new OrderItem();
            item.setCount(2);
            assertThatThrownBy(() -> item.setPricePerUnit(new BigDecimal(price)))
                    .isInstanceOf(OrderRequestException.class);
        }
    }
}
