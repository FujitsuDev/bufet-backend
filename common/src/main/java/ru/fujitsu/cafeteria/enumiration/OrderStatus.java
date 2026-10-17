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
    IN_PROGRESS("Готовится"),
    READY("Готов"),
    DONE("Завершён"),
    CANCELLED("Отменён");

    private final String translate;

    public static final Map<OrderStatus, EnumSet<OrderStatus>> statusTransitMap = Map.of(
            NOT_PAID, EnumSet.of(PAID),
            PAID, EnumSet.of(ACCEPTED, CANCELLED),
            IN_PROGRESS, EnumSet.of(READY, CANCELLED),
            READY, EnumSet.of(DONE, CANCELLED)
    );

    public static final EnumSet<OrderStatus> updatableStatuses = EnumSet.of(NOT_PAID);
}
