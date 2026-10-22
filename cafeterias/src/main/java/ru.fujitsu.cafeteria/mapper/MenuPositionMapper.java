package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.MenuPosition;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.CreateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.MenuPositionCardDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto;

@Mapper(componentModel = "spring")
public interface MenuPositionMapper {
    MenuPositionCardDto toDto(MenuPosition entity);

    MenuPosition update(@MappingTarget MenuPosition menuPosition, UpdateMenuPositionDto dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", source = "product")
    @Mapping(target = "cafeteria", source = "cafeteria")
    @Mapping(target = "availableCount", source = "dto.availableCount")
    @Mapping(target = "pricePerUnit", source = "dto.pricePerUnit")
    MenuPosition create(Cafeteria cafeteria, Product product, CreateMenuPositionDto dto);
}
