package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.MenuPosition;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.CreateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.MenuPositionCardDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto;

@Mapper(componentModel = "spring")
public interface MenuPositionMapper {
    MenuPositionCardDto toDto(MenuPosition entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "availableCount", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "pricePerUnit", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    MenuPosition update(@MappingTarget MenuPosition menuPosition, UpdateMenuPositionDto dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "product", source = "product")
    @Mapping(target = "cafeteria", source = "cafeteria")
    @Mapping(target = "availableCount", source = "dto.availableCount", defaultValue = "0")
    @Mapping(target = "pricePerUnit", source = "dto.pricePerUnit")
    MenuPosition create(Cafeteria cafeteria, Product product, CreateMenuPositionDto dto);
}
