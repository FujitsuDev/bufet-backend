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
import ru.fujitsu.cafeteria.dto.order.UpdateOrderDto;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.dto.filter.OrderFilter;
import ru.fujitsu.cafeteria.dto.order.CreateOrderDto;
import ru.fujitsu.cafeteria.dto.order.OrderClientDto;
import ru.fujitsu.cafeteria.mapper.OrderMapper;
import ru.fujitsu.cafeteria.service.OrderService;

@Tag(
        name = "API Покупателей"
)
@RestController
@RequestMapping("client/my-orders")
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PACKAGE)
public class ClientOrderController {

    OrderService service;
    OrderMapper mapper;

    @Operation(
            summary = "Получение заказов покупателя"
    )
    @GetMapping
    public Page<OrderClientDto> getMyOrders(
            @RequestParam Pageable pageable,
            @RequestParam OrderFilter filter,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return service.getWithPaginationByClient(pageable, filter, principal.getId())
                .map(mapper::toClientDto);
    }

    @Operation(
            summary = "Создание заказа"
    )
    @PostMapping
    public OrderClientDto create(
            @RequestBody CreateOrderDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return mapper.toClientDto(service.create(dto, principal));
    }

    @Operation(
            summary = "Обновление заказа покупателя"
    )
    @PutMapping("{id}")
    public void update(
            @PathVariable Long id,
            @RequestBody UpdateOrderDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.update(id, dto, principal);
    }

    @Operation(
            summary = "Отмена заказа покупателя"
    )
    @PostMapping("{id}/cancel")
    public void cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.cancelByClient(id, principal);
    }
}
