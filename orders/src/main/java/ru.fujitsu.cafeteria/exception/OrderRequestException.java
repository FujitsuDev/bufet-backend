package ru.fujitsu.cafeteria.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.List;

@Getter
public class OrderRequestException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<StockShortage> shortages;

    public OrderRequestException(HttpStatus status, String code, String message) {
        this(status, code, message, List.of());
    }

    public OrderRequestException(List<StockShortage> shortages) {
        this(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Недостаточно доступных единиц товара", List.copyOf(shortages));
    }

    private OrderRequestException(HttpStatus status, String code, String message, List<StockShortage> shortages) {
        super(message);
        this.status = status;
        this.code = code;
        this.shortages = shortages;
    }

    public record StockShortage(Long menuPositionId, Long productId, int requested, int available) {
    }
}
