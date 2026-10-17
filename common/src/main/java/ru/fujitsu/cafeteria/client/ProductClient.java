package ru.fujitsu.cafeteria.client;

import ru.fujitsu.cafeteria.dto.share.ProductShareDto;

import java.util.List;

public interface ProductClient {
    List<ProductShareDto> getInfoByIds(List<Long> ids);
}
