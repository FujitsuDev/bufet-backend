package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import ru.fujitsu.cafeteria.db.Category;
import ru.fujitsu.cafeteria.dto.category.CategoryDto;
import ru.fujitsu.cafeteria.dto.category.CreateCategoryDto;
import ru.fujitsu.cafeteria.dto.category.UpdateCategoryDto;
import ru.fujitsu.cafeteria.dto.share.CategoryShareDto;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoryMapper {
    CategoryDto toDto(Category entity);

    List<CategoryDto> toDtos(List<Category> entities);

    CategoryShareDto toInfoDto(Category entity);

    @Mapping(target = "id", ignore = true)
    Category create(CreateCategoryDto dto);

    @Mapping(target = "id", ignore = true)
    Category update(@MappingTarget Category category, UpdateCategoryDto dto);
}
