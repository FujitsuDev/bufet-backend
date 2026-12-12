package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.dto.cafeteria.CafeteriaScrollDto;
import ru.fujitsu.cafeteria.dto.cafeteria.CreateCafeteriaDto;
import ru.fujitsu.cafeteria.dto.cafeteria.UpdateCafeteriaDto;
import ru.fujitsu.cafeteria.dto.share.CafeteriaShareDto;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CafeteriaMapper {
    @Mapping(target = "acceptingOrders", ignore = true)
    @Mapping(target = "closesAt", ignore = true)
    CafeteriaScrollDto toScrollDto(Cafeteria entity);

    List<CafeteriaScrollDto> toScrollDtos(List<Cafeteria> entities);

    CafeteriaShareDto toInfoDto(Cafeteria cafeteria);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "menuPositions", ignore = true)
    @Mapping(target = "sellerIds", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "onBreak", ignore = true)
    Cafeteria create(CreateCafeteriaDto dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "menuPositions", ignore = true)
    @Mapping(target = "sellerIds", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "onBreak", ignore = true)
    void update(@MappingTarget Cafeteria cafeteria, UpdateCafeteriaDto dto);
}
