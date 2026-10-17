package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import ru.fujitsu.cafeteria.db.Category;
import ru.fujitsu.cafeteria.dto.share.CategoryShareDto;
import ru.fujitsu.cafeteria.dto.category.CategoryDto;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoryMapper {
    CategoryDto toDto(Category entity);

    List<CategoryDto> toDtos(List<Category> entities);

    CategoryShareDto toInfoDto(Category entity);
}
