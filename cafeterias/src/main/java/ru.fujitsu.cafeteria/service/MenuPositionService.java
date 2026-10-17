package ru.fujitsu.cafeteria.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ru.fujitsu.cafeteria.db.MenuPosition;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.CreateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.filter.MenuPositionFilter;

public interface MenuPositionService {
    Page<MenuPosition> findAll(Long cafeteriaId, Pageable page, MenuPositionFilter filter);

    void update(Long menuPositionId, Long cafeteriaId, UpdateMenuPositionDto dto);

    void delete(Long menuPositionId, Long cafeteriaId);

    void create(Long cafeteriaId, CreateMenuPositionDto dto);
}
