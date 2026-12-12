package ru.fujitsu.cafeteria.controller.cafeteria.seller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PatchMapping;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.service.CafeteriaService;
import ru.fujitsu.cafeteria.service.SellerShiftService;

import java.time.Instant;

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
    SellerShiftService shifts;

    @GetMapping
    public SellerCafeteria getMyCafeteria(@AuthenticationPrincipal UserPrincipal principal) {
        return cafeterias.findBySellerId(principal.getId())
                .map(cafeteria -> new SellerCafeteria(cafeteria.getId(), cafeteria.getTitle(), cafeteria.isActive(),
                        cafeteria.isOnBreak(), shifts.current(principal.getId(), cafeteria.getId())))
                .orElseThrow(() -> new AccessDeniedException("Seller has no current cafeteria assignment"));
    }

    public record SellerCafeteria(Long id, String title, boolean active, boolean onBreak, SellerShiftService.Shift shift) {}

    public record ShiftRequest(@NotNull Instant startsAt, @NotNull Instant endsAt) {}

    @PutMapping("/shift")
    public void openShift(@Valid @RequestBody ShiftRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        shifts.open(principal.getId(), request.startsAt(), request.endsAt());
    }

    @DeleteMapping("/shift")
    public void endShift(@AuthenticationPrincipal UserPrincipal principal) {
        shifts.end(principal.getId());
    }

    @PatchMapping("/break")
    public void setBreak(@RequestParam("active") boolean active, @AuthenticationPrincipal UserPrincipal principal) {
        shifts.setBreak(principal.getId(), active);
    }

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
