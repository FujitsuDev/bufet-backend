package ru.fujitsu.cafeteria.controller.cafeteria.seller;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.CreateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto;
import ru.fujitsu.cafeteria.mapper.MenuPositionMapper;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.service.MenuPositionService;

@RestController
@RequestMapping("seller/my-cafeteria/menu-positions")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class SellerMenuPositionsController {

    MenuPositionService service;
    MenuPositionMapper mapper;

    @PostMapping
    public void create(
            @RequestBody CreateMenuPositionDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.create(principal.getCafeteriaId(), dto);
    }

    @PutMapping("{id}")
    public void update(
            @PathVariable Long id,
            @RequestBody UpdateMenuPositionDto dto,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.update(id, principal.getCafeteriaId(), dto);
    }

    @DeleteMapping("{id}")
    public void delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.delete(id, principal.getCafeteriaId());
    }
}
