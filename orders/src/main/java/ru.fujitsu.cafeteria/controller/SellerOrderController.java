package ru.fujitsu.cafeteria.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.dto.filter.OrderFilter;
import ru.fujitsu.cafeteria.dto.order.OrderSellerDto;
import ru.fujitsu.cafeteria.mapper.OrderMapper;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.service.OrderService;

@Tag(
        name = "API Продавцов"
)
@RestController
@RequestMapping("seller/my-cafeteria/orders")
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PACKAGE)
public class SellerOrderController {

    OrderService service;
    OrderMapper mapper;

    @Operation(
            summary = "Получение заказов буфета продавца"
    )
    @GetMapping
    public Page<OrderSellerDto> getMyCafeteriaOrders(
            Pageable pageable,
            OrderFilter filter,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return service.getWithPaginationBySeller(pageable, filter, principal.getId())
                .map(mapper::toSellerDto);
    }

    @Operation(
            summary = "Принять заказ"
    )
    @PatchMapping("{id}/accept")
    public void accept(
            @PathVariable(name = "id") Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.accept(id, principal);
    }

    @Operation(
            summary = "Сообшить о готовности заказа"
    )
    @PatchMapping("{id}/ready")
    public void ready(
            @PathVariable(name = "id") Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.ready(id, principal);
    }

    @Operation(
            summary = "Отклонить заказ продавцу"
    )
    @PatchMapping("{id}/cancel")
    public void cancel(
            @PathVariable(name = "id") Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.cancelBySeller(id, principal);
    }

    @Operation(
            summary = "Выдать заказ"
    )
    @PatchMapping("{id}/hand-over")
    public void handOver(
            @PathVariable(name = "id") Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.handOver(id, principal);
    }
}
