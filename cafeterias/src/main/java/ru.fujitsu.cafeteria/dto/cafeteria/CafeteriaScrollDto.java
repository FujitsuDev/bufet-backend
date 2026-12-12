package ru.fujitsu.cafeteria.dto.cafeteria;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import java.time.Instant;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CafeteriaScrollDto {
    Long id;

    String title;

    String address;
    boolean onBreak;
    boolean acceptingOrders;
    Instant closesAt;
}
