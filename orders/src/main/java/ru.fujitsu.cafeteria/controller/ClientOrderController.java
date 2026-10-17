package ru.fujitsu.cafeteria.controller;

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

@RestController
@RequestMapping("client/my-orders")
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PACKAGE)
public class ClientOrderController {

    OrderService service;
    OrderMapper mapper;

    @GetMapping
    public Page<OrderClientDto> getMyOrders(
            @RequestParam Pageable pageable,
            @RequestParam OrderFilter filter,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return service.getWithPaginationByClient(pageable, filter, principal.getUserId())
                .map(mapper::toClientDto);
    }

    @PostMapping
    public OrderClientDto create(
            @RequestBody CreateOrderDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return mapper.toClientDto(service.create(dto, principal));
    }

    @PutMapping("{id}")
    public void update(
            @PathVariable Long id,
            @RequestBody UpdateOrderDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.update(id, dto, principal);
    }

    @PostMapping("{id}/cancel")
    public void cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.cancelByClient(id, principal);
    }
}
