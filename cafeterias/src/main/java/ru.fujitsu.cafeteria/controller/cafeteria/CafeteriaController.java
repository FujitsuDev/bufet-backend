package ru.fujitsu.cafeteria.controller.cafeteria;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.fujitsu.cafeteria.dto.cafeteria.CafeteriaScrollDto;
import ru.fujitsu.cafeteria.mapper.CafeteriaMapper;
import ru.fujitsu.cafeteria.service.CafeteriaService;

import java.util.List;

@RestController
@RequestMapping("cafeterias")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class CafeteriaController {

    CafeteriaService service;
    CafeteriaMapper mapper;

    @GetMapping
    public List<CafeteriaScrollDto> getAll() {
        return mapper.toScrollDtos(service.findAll());
    }

}

