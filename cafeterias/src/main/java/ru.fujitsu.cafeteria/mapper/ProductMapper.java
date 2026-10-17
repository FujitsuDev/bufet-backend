package ru.fujitsu.cafeteria.mapper;

import org.mapstruct.Mapper;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.dto.share.ProductShareDto;

import java.util.List;

@Mapper(componentModel = "spring", uses = CategoryMapper.class)
public interface ProductMapper {

    ProductShareDto toInfoDto(Product entity);

    List<ProductShareDto> toInfoDtos(List<Product> entities);
}
