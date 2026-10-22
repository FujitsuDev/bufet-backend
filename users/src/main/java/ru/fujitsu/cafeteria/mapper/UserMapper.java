package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.UserCreateDto;

@Mapper(componentModel = "spring")
public interface UserMapper {

    User create(UserCreateDto dto);

}
