package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.UserCreateDto;
import ru.fujitsu.cafeteria.dto.UserResponseDto;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "enabled", ignore = true)
    @Mapping(target = "sessionInvalidatedAt", ignore = true)
    User create(UserCreateDto dto);

    UserResponseDto toResponseDto(User user);

}
