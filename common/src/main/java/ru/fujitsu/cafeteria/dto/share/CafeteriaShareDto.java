package ru.fujitsu.cafeteria.dto.share;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@NoArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CafeteriaShareDto {
    Long id;

    Long sellerId;

    String title;

    String address;

    boolean isActive;
}
