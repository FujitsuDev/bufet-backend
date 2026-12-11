package ru.fujitsu.cafeteria.controller.cafeteria.seller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.service.CafeteriaService;

@Tag(
        name = "API Продавцов"
)
@RestController
@RequestMapping("seller/my-cafeteria")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class SellerCafeteriaController {

    CafeteriaService service;
    CafeteriaRepository cafeterias;

    @GetMapping
    public SellerCafeteria getMyCafeteria(@AuthenticationPrincipal UserPrincipal principal) {
        return cafeterias.findBySellerId(principal.getId())
                .map(cafeteria -> new SellerCafeteria(cafeteria.getId(), cafeteria.getTitle(), cafeteria.isActive()))
                .orElseThrow(() -> new AccessDeniedException("Seller has no current cafeteria assignment"));
    }

    public record SellerCafeteria(Long id, String title, boolean active) {}

    @Operation(
            summary = "Переключение доступности буфета"
    )
    @PatchMapping("/switch-status")
    public void switchStatus(
            @RequestParam("newActiveState") boolean newActiveState,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        service.updateActiveState(principal.getId(), newActiveState);
    }

}
