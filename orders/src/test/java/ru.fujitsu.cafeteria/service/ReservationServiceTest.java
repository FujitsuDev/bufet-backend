package ru.fujitsu.cafeteria.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.fujitsu.cafeteria.client.MenuStockClient;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.db.OrderItem;
import ru.fujitsu.cafeteria.db.repository.StockReservationRepository;
import ru.fujitsu.cafeteria.exception.OrderRequestException;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class ReservationServiceTest {
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-1.50"})
    void rejectsUnorderablePricesBeforeReservingStock(String value) {
        var stock = mock(MenuStockClient.class);
        var reservations = mock(StockReservationRepository.class);
        var service = new ReservationService(stock, reservations);
        var order = new Order();
        order.setId(1L);
        order.setCafeteriaId(1L);
        var item = new OrderItem();
        item.setProductId(2L);
        item.setCount(1);
        BigDecimal price = value == null ? null : new BigDecimal(value);
        when(stock.lockPositions(anyLong(), any(), any()))
                .thenReturn(List.of(new MenuStockClient.Position(3L, 2L, "Coffee", price, 5)));

        assertThatThrownBy(() -> service.synchronize(order, List.of(item)))
                .isInstanceOfSatisfying(OrderRequestException.class,
                        exception -> org.assertj.core.api.Assertions.assertThat(exception.getCode())
                                .isEqualTo("MENU_POSITION_NOT_ORDERABLE"));
        verify(stock, never()).setAvailableCounts(any());
        verify(reservations, never()).saveAll(any());
    }
}
