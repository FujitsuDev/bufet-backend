package ru.fujitsu.cafeteria.service;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ru.fujitsu.cafeteria.db.MenuPosition;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.CreateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.filter.MenuPositionFilter;

import java.util.UUID;

public interface MenuPositionService {
    Page<MenuPosition> findAll(Long cafeteriaId, Pageable page, MenuPositionFilter filter);

    void update(Long menuPositionId, UUID sellerId, @Valid UpdateMenuPositionDto dto);

    void delete(Long menuPositionId, UUID sellerId);

    void create(UUID sellerId, @Valid CreateMenuPositionDto dto);
}
