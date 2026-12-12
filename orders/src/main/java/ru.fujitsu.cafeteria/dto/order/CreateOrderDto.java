package ru.fujitsu.cafeteria.dto.order;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import ru.fujitsu.cafeteria.dto.order.orderitem.CreateOrderItemDto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateOrderDto {
    Long id;

    Long cafeteriaId;

    String cafeteriaAddress;

    @JsonProperty("idempotency_key")
    String idempotencyKey;

    BigDecimal expectedTotal;

    List<CreateOrderItemDto> items = new ArrayList<>();
}
