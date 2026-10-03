package ru.fujitsu.cafeteria.controller;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.fujitsu.cafeteria.auth.UserPrincipal;
import ru.fujitsu.cafeteria.dto.OrderClientDto;
import ru.fujitsu.cafeteria.dto.filter.OrderFilter;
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

}
