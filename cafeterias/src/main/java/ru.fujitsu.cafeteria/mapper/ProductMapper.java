package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import ru.fujitsu.cafeteria.db.Category;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.dto.product.CreateProductDto;
import ru.fujitsu.cafeteria.dto.product.MultipartProductDto;
import ru.fujitsu.cafeteria.dto.product.ProductListDto;
import ru.fujitsu.cafeteria.dto.product.UpdateProductDto;
import ru.fujitsu.cafeteria.dto.share.ProductShareDto;

import java.util.List;

@Mapper(componentModel = "spring", uses = CategoryMapper.class)
public interface ProductMapper {

    ProductShareDto toInfoDto(Product entity);

    List<ProductShareDto> toInfoDtos(List<Product> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", source = "category")
    @Mapping(target = "name", source = "dto.name")
    @Mapping(target = "pictureUrl", source = "dto.pictureUrl")
    @Mapping(target = "description", source = "dto.description")
    Product create(CreateProductDto dto, Category category);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", source = "category")
    @Mapping(target = "name", source = "dto.name")
    @Mapping(target = "pictureUrl", source = "pictureUrl")
    @Mapping(target = "description", source = "dto.description")
    Product create(MultipartProductDto dto, Category category, String pictureUrl);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", source = "category")
    @Mapping(target = "name", source = "dto.name")
    @Mapping(target = "pictureUrl", source = "dto.pictureUrl")
    @Mapping(target = "description", source = "dto.description")
    void update(@MappingTarget Product product, Category category, UpdateProductDto dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", source = "category")
    @Mapping(target = "name", source = "dto.name")
    @Mapping(target = "pictureUrl", ignore = true)
    @Mapping(target = "description", source = "dto.description")
    void update(@MappingTarget Product product, Category category, MultipartProductDto dto);

    @Mapping(target = "categoryTitle", source = "category.title")
    ProductListDto toListDto(Product product);
}
