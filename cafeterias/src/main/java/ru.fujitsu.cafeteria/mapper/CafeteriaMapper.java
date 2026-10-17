package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.dto.share.CafeteriaShareDto;
import ru.fujitsu.cafeteria.dto.cafeteria.CafeteriaScrollDto;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CafeteriaMapper {
    CafeteriaScrollDto toScrollDto(Cafeteria entity);

    List<CafeteriaScrollDto> toScrollDtos(List<Cafeteria> entities);

    CafeteriaShareDto toInfoDto(Cafeteria cafeteria);
}
