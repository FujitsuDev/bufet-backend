package ru.fujitsu.cafeteria.enumiration;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.EnumSet;
import java.util.Map;

@RequiredArgsConstructor
@Getter
public enum OrderStatus {

    NOT_PAID("Не оплачен"),
    PAID("Оплачен"),
    ACCEPTED("Принят"),
    READY("Готов"),
    DONE("Завершён"),
    CANCELLED("Отменён");

    private final String translate;

    public static final Map<OrderStatus, EnumSet<OrderStatus>> statusTransitMap = Map.of(
            NOT_PAID, EnumSet.of(PAID),
            PAID, EnumSet.of(ACCEPTED, CANCELLED),
            ACCEPTED, EnumSet.of(READY, CANCELLED),
            READY, EnumSet.of(DONE, CANCELLED),
            DONE, EnumSet.noneOf(OrderStatus.class)
    );

    public static final EnumSet<OrderStatus> updatableStatuses = EnumSet.of(NOT_PAID);
}
