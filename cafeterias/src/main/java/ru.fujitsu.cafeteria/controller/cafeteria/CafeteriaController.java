package ru.fujitsu.cafeteria.controller.cafeteria;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.fujitsu.cafeteria.dto.cafeteria.CafeteriaScrollDto;
import ru.fujitsu.cafeteria.mapper.CafeteriaMapper;
import ru.fujitsu.cafeteria.service.CafeteriaService;
import ru.fujitsu.cafeteria.service.SellerShiftService;

import java.util.List;

@Tag(
        name = "Публичное API"
)
@RestController
@RequestMapping("cafeterias")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class CafeteriaController {

    CafeteriaService service;
    CafeteriaMapper mapper;
    SellerShiftService shifts;

    @Operation(
            summary = "Получить все доступные буфеты"
    )
    @GetMapping
    public List<CafeteriaScrollDto> getAll() {
        return service.findAll().stream().map(cafeteria -> {
            var dto = mapper.toScrollDto(cafeteria);
            var closesAt = shifts.acceptingUntil(cafeteria);
            dto.setOnBreak(closesAt == null && cafeteria.isOnBreak());
            dto.setClosesAt(closesAt);
            dto.setAcceptingOrders(closesAt != null);
            return dto;
        }).toList();
    }

}

