package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.dto.ProductInfoDto;

import java.util.List;

@Mapper(componentModel = "spring", uses = CategoryMapper.class)
public interface ProductMapper {

    ProductInfoDto toInfoDto(Product entity);

    List<ProductInfoDto> toInfoDtos(List<Product> entities);
}
