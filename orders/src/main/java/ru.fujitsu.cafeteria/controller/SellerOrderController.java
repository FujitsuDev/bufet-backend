package ru.fujitsu.cafeteria.controller;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.dto.filter.OrderFilter;
import ru.fujitsu.cafeteria.dto.order.OrderSellerDto;
import ru.fujitsu.cafeteria.mapper.OrderMapper;
import ru.fujitsu.cafeteria.service.OrderService;

@RestController
@RequestMapping("seller/my-cafeteria/orders")
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PACKAGE)
public class SellerOrderController {

    OrderService service;
    OrderMapper mapper;

    @GetMapping
    public Page<OrderSellerDto> getMyCafeteriaOrders(
            @RequestParam Pageable pageable,
            @RequestParam OrderFilter filter,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return service.getWithPaginationBySeller(pageable, filter, principal.getUserId())
                .map(mapper::toSellerDto);
    }

    @PatchMapping("{id}/accept")
    public void accept(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.accept(id, principal);
    }

    @PatchMapping("{id}/ready")
    public void ready(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.ready(id, principal);
    }

    @PatchMapping("{id}/cancel")
    public void cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.cancelBySeller(id, principal);
    }

    @PatchMapping("{id}/hand-over")
    public void handOver(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.handOver(id, principal);
    }
}
