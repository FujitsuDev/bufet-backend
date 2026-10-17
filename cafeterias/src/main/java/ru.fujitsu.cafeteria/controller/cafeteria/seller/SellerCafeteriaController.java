package ru.fujitsu.cafeteria.controller.cafeteria.seller;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import ru.fujitsu.cafeteria.service.CafeteriaService;

@RestController
@RequestMapping("seller/my-cafeteria")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class SellerCafeteriaController {

    CafeteriaService service;

    @PatchMapping("/switch-status")
    public void switchStatus(@PathVariable Long id, @RequestParam boolean newActiveState) {
        service.updateActiveState(id, newActiveState);
    }

}
