package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.UserCreateDto;
import ru.fujitsu.cafeteria.dto.UserResponseDto;

@Mapper(componentModel = "spring")
public interface UserMapper {

    User create(UserCreateDto dto);

    UserResponseDto toResponseDto(User user);

}
