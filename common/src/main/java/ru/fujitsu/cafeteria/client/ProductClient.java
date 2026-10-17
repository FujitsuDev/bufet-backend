package ru.fujitsu.cafeteria.client;

import ru.fujitsu.cafeteria.dto.ProductInfoDto;

import java.util.List;

public interface ProductClient {
    List<ProductInfoDto> getInfoByIds(List<Long> ids);
}
