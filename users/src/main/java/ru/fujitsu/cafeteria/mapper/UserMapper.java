package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.UserCreateDto;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "id", ignore = true)
    User create(UserCreateDto dto);

}
