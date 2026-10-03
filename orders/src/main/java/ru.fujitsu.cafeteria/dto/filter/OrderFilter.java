package ru.fujitsu.cafeteria.dto.filter;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;

import java.time.LocalDateTime;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderFilter {

    String query;

    LocalDateTime pickupTimeFrom;

    LocalDateTime pickupTimeTo;

    OrderStatus status;

}
